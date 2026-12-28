package com.gatekeeper.SmartGatewayService.service;

import com.gatekeeper.SmartGatewayService.dto.responseDto.GatewayErrorResponse;
import com.gatekeeper.SmartGatewayService.dto.responseDto.GatewayRoute;
import com.gatekeeper.SmartGatewayService.dto.responseDto.HeaderRule;
import com.gatekeeper.SmartGatewayService.event.AnalyticsEventPublisher;
import com.gatekeeper.SmartGatewayService.exception.GatewayPolicyException;
import com.gatekeeper.SmartGatewayService.model.CompiledRoute;
import com.gatekeeper.SmartGatewayService.model.RateLimitResult;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class GatewayService {
    private static final Set<String> HOP_HEADERS=Set.of("connection","keep-alive","proxy-authenticate","proxy-authorization","te","trailers","transfer-encoding","upgrade","host","content-length");
    private final RouteRegistry routeRegistry; private final ObjectMapper mapper;
    private final RateLimitService rateLimitService; private final IdempotencyService idempotencyService;
    private final AnalyticsEventPublisher analytics;
    public GatewayService(RouteRegistry routeRegistry,ObjectMapper mapper,RateLimitService rateLimitService,
            IdempotencyService idempotencyService,AnalyticsEventPublisher analytics) {
        this.routeRegistry=routeRegistry; this.mapper=mapper; this.rateLimitService=rateLimitService;
        this.idempotencyService=idempotencyService; this.analytics=analytics;
    }
    public ResponseEntity<byte[]> handle(HttpServletRequest request) {
        long started=System.nanoTime(); String cid=correlationId(request); GatewayRoute route=null;
        ResponseEntity<byte[]> response;
        try {
            Optional<CompiledRoute> match=routeRegistry.find(request.getRequestURI());
            if(match.isEmpty()) response=error(HttpStatus.NOT_FOUND,"No active route matches this request",cid,null);
            else {
                CompiledRoute compiled=match.get(); route=compiled.getGatewayRoute();
                if(route.getAllowedMethods()==null || !route.getAllowedMethods().contains(request.getMethod())) {
                    HttpHeaders h=new HttpHeaders(); h.set(HttpHeaders.ALLOW, String.join(", ", route.getAllowedMethods()));
                    response=error(HttpStatus.METHOD_NOT_ALLOWED,"HTTP method is not allowed for this route",cid,h);
                } else response=execute(request,compiled,cid);
            }
        } catch(GatewayPolicyException ex) { response=error(ex.getStatus(),ex.getMessage(),cid,null); }
          catch(Exception ex) { response=error(HttpStatus.BAD_GATEWAY,"Gateway could not complete the upstream request",cid,null); }
        long durationMs=(System.nanoTime()-started)/1_000_000L;
        analytics.publish(route==null?null:route.getOrganizationId(), route==null?null:route.getOrganizationId(),
                route==null?null:route.getRouteId(), request.getMethod(), request.getRequestURI(),
                response.getStatusCode().value(), durationMs, cid, clientIp(request));
        return response;
    }
    // Separate execution wrapper keeps analytics publication independent of all return branches.
    private ResponseEntity<byte[]> execute(HttpServletRequest req,CompiledRoute compiled,String cid) throws Exception {
        GatewayRoute route=compiled.getGatewayRoute(); String clientIp=clientIp(req);
        RateLimitResult limit=rateLimitService.check(route,clientIp);
        HttpHeaders policy=rateLimitHeaders(limit);
        if(!limit.isAllowed()) { policy.set(HttpHeaders.RETRY_AFTER,String.valueOf(limit.getRetryAfterSeconds()));
            return error(HttpStatus.TOO_MANY_REQUESTS,"Rate limit exceeded",cid,policy); }
        String idemKey=req.getHeader("Idempotency-Key"); String scope=route.getOrganizationId()+":"+route.getRouteId();
        if(route.isIdempotencyEnabled() && "POST".equalsIgnoreCase(req.getMethod()) && idemKey!=null) {
            Optional<IdempotencyService.CachedResponse> cached=idempotencyService.find(scope,idemKey);
            if(cached.isPresent()) { var c=cached.get(); HttpHeaders h=new HttpHeaders(); h.setContentType(MediaType.parseMediaType(c.contentType())); h.set("X-Correlation-ID",cid); h.set("Idempotency-Replayed","true"); return new ResponseEntity<>(c.body(),h,HttpStatusCode.valueOf(c.status())); }
        }
        String target=targetUri(compiled,req);
        HttpClient client=HttpClient.newBuilder().connectTimeout(Duration.ofMillis(timeout(route))).followRedirects(HttpClient.Redirect.NEVER).build();
        HttpRequest.Builder b=HttpRequest.newBuilder(URI.create(target)).timeout(Duration.ofMillis(timeout(route)));
        HttpHeaders incoming=new HttpHeaders(); Collections.list(req.getHeaderNames()).forEach(n->Collections.list(req.getHeaders(n)).forEach(v->incoming.add(n,v)));
        applyRules(incoming,route.getHeaderRules(),"REQUEST");
        incoming.forEach((name,values)->{ if(!HOP_HEADERS.contains(name.toLowerCase(Locale.ROOT))) values.forEach(v->b.header(name,v)); });
        b.header("X-Correlation-ID",cid);
        byte[] body=req.getInputStream().readAllBytes();
        HttpRequest.BodyPublisher publisher=body.length==0?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofByteArray(body);
        b.method(req.getMethod(),publisher);
        HttpResponse<byte[]> upstream=client.send(b.build(),HttpResponse.BodyHandlers.ofByteArray());
        HttpHeaders out=new HttpHeaders(); upstream.headers().map().forEach((k,v)->{if(!HOP_HEADERS.contains(k.toLowerCase(Locale.ROOT))) v.forEach(x->out.add(k,x));});
        applyRules(out,route.getHeaderRules(),"RESPONSE"); out.set("X-Correlation-ID",cid);
        policy.forEach((k,v)->out.put(k,v));
        ResponseEntity<byte[]> result=new ResponseEntity<>(upstream.body(),out,HttpStatusCode.valueOf(upstream.statusCode()));
        if(route.isIdempotencyEnabled() && "POST".equalsIgnoreCase(req.getMethod()) && idemKey!=null && upstream.statusCode()<500)
            idempotencyService.save(scope,idemKey,upstream.statusCode(),out.getFirst(HttpHeaders.CONTENT_TYPE),upstream.body());
        return result;
    }
    private String targetUri(CompiledRoute route,HttpServletRequest req) {
        String base=route.getGatewayRoute().getTargetBaseUrl().replaceAll("/+$","");
        String source=route.getSourcePathPrefix(); String path=req.getRequestURI();
        String suffix=path.length()>=source.length()?path.substring(source.length()):"";
        String prefix=route.getGatewayRoute().getTargetPathPrefix()==null?"":route.getGatewayRoute().getTargetPathPrefix();
        String normalizedPrefix=prefix.isBlank()?"":(prefix.startsWith("/")?prefix:"/"+prefix);
        String joined=base+normalizedPrefix+suffix;
        return joined+(req.getQueryString()==null?"":"?"+req.getQueryString());
    }
    private int timeout(GatewayRoute r) { return r.getResponseTimeoutMs()==null?10000:Math.max(100,r.getResponseTimeoutMs()); }
    private void applyRules(HttpHeaders headers,List<HeaderRule> rules,String direction) {
        if(rules==null)return; for(HeaderRule r:rules) if(direction.equalsIgnoreCase(r.getDirection()) && r.getHeaderName()!=null) {
            String action=r.getAction()==null?"":r.getAction().toUpperCase(Locale.ROOT);
            switch(action) { case "REMOVE" -> headers.remove(r.getHeaderName()); case "SET" -> headers.set(r.getHeaderName(),r.getHeaderValue()); case "ADD" -> headers.add(r.getHeaderName(),r.getHeaderValue()); default -> { } }
        }
    }
    private String clientIp(HttpServletRequest r) { String forwarded=r.getHeader("X-Forwarded-For"); return forwarded==null?r.getRemoteAddr():forwarded.split(",")[0].trim(); }
    private String correlationId(HttpServletRequest r) { String v=r.getHeader("X-Correlation-ID"); return v==null||v.isBlank()?UUID.randomUUID().toString():v; }
    private HttpHeaders rateLimitHeaders(RateLimitResult r) { HttpHeaders h=new HttpHeaders(); if(r.getLimit()>0){h.set("X-RateLimit-Limit",String.valueOf(r.getLimit()));h.set("X-RateLimit-Remaining",String.valueOf(r.getRemaining()));}return h; }
    private ResponseEntity<byte[]> error(HttpStatus status,String message,String cid,HttpHeaders extra) {
        GatewayErrorResponse body=new GatewayErrorResponse(status.value(),message,cid, LocalDateTime.now());
        HttpHeaders h=extra==null?new HttpHeaders():extra; h.setContentType(MediaType.APPLICATION_JSON);h.set("X-Correlation-ID",cid);
        return ResponseEntity.status(status).headers(h).body(mapper.writeValueAsBytes(body));
    }
}

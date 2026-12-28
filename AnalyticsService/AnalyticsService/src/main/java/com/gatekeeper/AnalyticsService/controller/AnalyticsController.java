package com.gatekeeper.AnalyticsService.controller;
import com.gatekeeper.AnalyticsService.model.ApiAnalyticsEvent;
import com.gatekeeper.AnalyticsService.service.AnalyticsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.*;
@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {
    private final AnalyticsService service;
    public AnalyticsController(AnalyticsService service){this.service=service;}
    private Instant defaultFrom(Instant from){return from==null?Instant.now().minusSeconds(86400):from;}
    private Instant defaultTo(Instant to){return to==null?Instant.now():to;}
    @GetMapping("/summary") public ResponseEntity<Map<String,Object>> summary(@RequestParam(required=false) Instant from,@RequestParam(required=false) Instant to){return ResponseEntity.ok(service.summary(defaultFrom(from),defaultTo(to)));}
    @GetMapping("/timeseries") public ResponseEntity<List<Map<String,Object>>> timeseries(@RequestParam(required=false) Instant from,@RequestParam(required=false) Instant to,@RequestParam(defaultValue="hour") String interval){return ResponseEntity.ok(service.timeseries(defaultFrom(from),defaultTo(to),interval));}
    @GetMapping("/tenants/{tenantId}") public ResponseEntity<List<ApiAnalyticsEvent>> tenant(@PathVariable String tenantId,@RequestParam(required=false) Instant from,@RequestParam(required=false) Instant to){return ResponseEntity.ok(service.tenantEvents(tenantId,defaultFrom(from),defaultTo(to)));}
    @GetMapping("/routes/{routeId}") public ResponseEntity<List<ApiAnalyticsEvent>> route(@PathVariable String routeId,@RequestParam(required=false) Instant from,@RequestParam(required=false) Instant to){return ResponseEntity.ok(service.routeEvents(routeId,defaultFrom(from),defaultTo(to)));}
    @GetMapping("/health") public Map<String,String> health(){return Map.of("service","AnalyticsService","status","UP");}
}

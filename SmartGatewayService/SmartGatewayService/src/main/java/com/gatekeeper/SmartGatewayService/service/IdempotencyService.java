package com.gatekeeper.SmartGatewayService.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Base64;
import java.util.Optional;

@Service
public class IdempotencyService {
    private final StringRedisTemplate redis;
    public IdempotencyService(StringRedisTemplate redis) { this.redis=redis; }
    public Optional<CachedResponse> find(String scope, String clientKey) {
        if(clientKey==null || clientKey.isBlank()) return Optional.empty();
        String raw=redis.opsForValue().get(redisKey(scope,clientKey));
        if(raw==null) return Optional.empty();
        String[] p=raw.split("\\.",3);
        if(p.length!=3) return Optional.empty();
        return Optional.of(new CachedResponse(Integer.parseInt(p[0]),new String(Base64.getUrlDecoder().decode(p[1]),StandardCharsets.UTF_8),Base64.getDecoder().decode(p[2])));
    }
    public void save(String scope, String clientKey, int status, String contentType, byte[] body) {
        if(clientKey==null || clientKey.isBlank()) return;
        String encodedType=Base64.getUrlEncoder().withoutPadding().encodeToString((contentType==null?"application/octet-stream":contentType).getBytes(StandardCharsets.UTF_8));
        String raw=status+"."+encodedType+"."+Base64.getEncoder().encodeToString(body==null?new byte[0]:body);
        redis.opsForValue().set(redisKey(scope,clientKey),raw, Duration.ofHours(24));
    }
    private String redisKey(String scope,String key) {
        try { byte[] digest=MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8));
            return "gateway:idempotency:"+scope+":"+Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch(Exception e) { throw new IllegalStateException(e); }
    }
    public record CachedResponse(int status,String contentType,byte[] body) {}
}

package com.gatekeeper.SmartGatewayService.event;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class AnalyticsEventPublisher {
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper mapper;
    private final String topic;
    public AnalyticsEventPublisher(KafkaTemplate<String,String> kafkaTemplate, ObjectMapper mapper,
            @Value("${gateway.kafka.analytics-topic:gateway-analytics-events}") String topic) {
        this.kafkaTemplate=kafkaTemplate; this.mapper=mapper; this.topic=topic;
    }
    public void publish(Long tenantId, Long organizationId, String routeId, String method,
            String path, int status, long durationMs, String correlationId, String clientIp) {
        Map<String,Object> event=new LinkedHashMap<>();
        event.put("eventId", java.util.UUID.randomUUID().toString());
        event.put("tenantId", tenantId == null ? String.valueOf(organizationId) : String.valueOf(tenantId));
        event.put("organizationId", organizationId == null ? null : String.valueOf(organizationId));
        event.put("apiId", routeId); event.put("routeId", routeId); event.put("method", method);
        event.put("path", path); event.put("statusCode", status); event.put("responseTimeMs", durationMs);
        event.put("timestamp", Instant.now().toString()); event.put("success", status >= 200 && status < 400);
        event.put("correlationId", correlationId); event.put("clientIp", clientIp);
        try { kafkaTemplate.send(topic, routeId == null ? "unmatched" : routeId, mapper.writeValueAsString(event)); }
        catch (Exception ex) { /* analytics must never break the customer request */ }
    }
}

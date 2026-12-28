package com.gatekeeper.AnalyticsService.event;
import com.gatekeeper.AnalyticsService.model.ApiAnalyticsEvent;
import com.gatekeeper.AnalyticsService.repository.ApiAnalyticsEventRepository;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;
import java.time.Instant;
@Component
public class AnalyticsEventConsumer {
    private final ObjectMapper mapper; private final ApiAnalyticsEventRepository repository;
    public AnalyticsEventConsumer(ObjectMapper mapper,ApiAnalyticsEventRepository repository){this.mapper=mapper;this.repository=repository;}
    @KafkaListener(topics="${analytics.kafka.topic}",groupId="${spring.kafka.consumer.group-id}")
    public void consume(String payload) {
        try { ApiAnalyticsEvent event=mapper.readValue(payload,ApiAnalyticsEvent.class);
            if(event.getTimestamp()==null) event.setTimestamp(Instant.now());
            if(event.getEventId()!=null && repository.existsById(event.getEventId())) return;
            if(event.getEventId()!=null) event.setId(event.getEventId());
            repository.save(event);
        } catch(Exception ex) { throw new IllegalArgumentException("Invalid analytics event payload",ex); }
    }
}

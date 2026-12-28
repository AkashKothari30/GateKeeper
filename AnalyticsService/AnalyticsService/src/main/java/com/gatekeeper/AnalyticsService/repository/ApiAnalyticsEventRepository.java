package com.gatekeeper.AnalyticsService.repository;
import com.gatekeeper.AnalyticsService.model.ApiAnalyticsEvent;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.time.Instant;
import java.util.List;
public interface ApiAnalyticsEventRepository extends MongoRepository<ApiAnalyticsEvent,String> {
    List<ApiAnalyticsEvent> findByTenantIdAndTimestampBetween(String tenantId,Instant from,Instant to);
    List<ApiAnalyticsEvent> findByRouteIdAndTimestampBetween(String routeId,Instant from,Instant to);
}

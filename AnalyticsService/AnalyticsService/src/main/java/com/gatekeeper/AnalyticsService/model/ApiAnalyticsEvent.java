package com.gatekeeper.AnalyticsService.model;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;

@Document(collection="api_analytics_events")
public class ApiAnalyticsEvent {
    @Id private String id;
    private String eventId, tenantId, organizationId, apiId, routeId, method, path, correlationId, clientIp;
    private Integer statusCode; private Long responseTimeMs; private Instant timestamp; private Boolean success;
    public ApiAnalyticsEvent() {}
    public String getId(){return id;} public void setId(String v){id=v;}
    public String getEventId(){return eventId;} public void setEventId(String v){eventId=v;}
    public String getTenantId(){return tenantId;} public void setTenantId(String v){tenantId=v;}
    public String getOrganizationId(){return organizationId;} public void setOrganizationId(String v){organizationId=v;}
    public String getApiId(){return apiId;} public void setApiId(String v){apiId=v;}
    public String getRouteId(){return routeId;} public void setRouteId(String v){routeId=v;}
    public String getMethod(){return method;} public void setMethod(String v){method=v;}
    public String getPath(){return path;} public void setPath(String v){path=v;}
    public String getCorrelationId(){return correlationId;} public void setCorrelationId(String v){correlationId=v;}
    public String getClientIp(){return clientIp;} public void setClientIp(String v){clientIp=v;}
    public Integer getStatusCode(){return statusCode;} public void setStatusCode(Integer v){statusCode=v;}
    public Long getResponseTimeMs(){return responseTimeMs;} public void setResponseTimeMs(Long v){responseTimeMs=v;}
    public Instant getTimestamp(){return timestamp;} public void setTimestamp(Instant v){timestamp=v;}
    public Boolean getSuccess(){return success;} public void setSuccess(Boolean v){success=v;}
}

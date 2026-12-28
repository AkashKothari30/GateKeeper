package com.gatekeeper.AnalyticsService.service;
import com.gatekeeper.AnalyticsService.model.ApiAnalyticsEvent;
import com.gatekeeper.AnalyticsService.repository.ApiAnalyticsEventRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;
@Service
public class AnalyticsService {
    private final ApiAnalyticsEventRepository repository;
    public AnalyticsService(ApiAnalyticsEventRepository repository){this.repository=repository;}
    public Map<String,Object> summary(Instant from,Instant to) {
        List<ApiAnalyticsEvent> events=repository.findAll(Sort.by(Sort.Direction.DESC,"timestamp")).stream()
                .filter(e->e.getTimestamp()!=null && !e.getTimestamp().isBefore(from) && !e.getTimestamp().isAfter(to)).toList();
        long total=events.size(), success=events.stream().filter(e->Boolean.TRUE.equals(e.getSuccess())).count();
        long errors=events.stream().filter(e->e.getStatusCode()!=null && e.getStatusCode()>=400).count();
        double avg=events.stream().map(ApiAnalyticsEvent::getResponseTimeMs).filter(Objects::nonNull).mapToLong(Long::longValue).average().orElse(0);
        Map<String,Long> byStatus=events.stream().filter(e->e.getStatusCode()!=null).collect(Collectors.groupingBy(e->String.valueOf(e.getStatusCode()),TreeMap::new,Collectors.counting()));
        Map<String,Long> byRoute=events.stream().collect(Collectors.groupingBy(e->e.getRouteId()==null?"unknown":e.getRouteId(),Collectors.counting()));
        Map<String,Object> out=new LinkedHashMap<>(); out.put("from",from);out.put("to",to);out.put("totalRequests",total);out.put("successfulRequests",success);out.put("failedRequests",errors);out.put("successRatePercent",total==0?0:Math.round(success*10000.0/total)/100.0);out.put("averageResponseTimeMs",Math.round(avg*100.0)/100.0);out.put("statusCodeBreakdown",byStatus);out.put("routeUsage",byRoute);return out;
    }
    public List<Map<String,Object>> timeseries(Instant from,Instant to,String interval) {
        List<ApiAnalyticsEvent> events=repository.findAll().stream().filter(e->e.getTimestamp()!=null&&!e.getTimestamp().isBefore(from)&&!e.getTimestamp().isAfter(to)).toList();
        Map<String,List<ApiAnalyticsEvent>> buckets=events.stream().collect(Collectors.groupingBy(e->bucket(e.getTimestamp(),interval),TreeMap::new,Collectors.toList()));
        List<Map<String,Object>> out=new ArrayList<>(); buckets.forEach((key,items)->{Map<String,Object> row=new LinkedHashMap<>();row.put("bucket",key);row.put("requests",items.size());row.put("errors",items.stream().filter(e->e.getStatusCode()!=null&&e.getStatusCode()>=400).count());row.put("averageResponseTimeMs",items.stream().map(ApiAnalyticsEvent::getResponseTimeMs).filter(Objects::nonNull).mapToLong(Long::longValue).average().orElse(0));out.add(row);});return out;
    }
    public List<ApiAnalyticsEvent> tenantEvents(String tenant,Instant from,Instant to){return repository.findByTenantIdAndTimestampBetween(tenant,from,to);}
    public List<ApiAnalyticsEvent> routeEvents(String route,Instant from,Instant to){return repository.findByRouteIdAndTimestampBetween(route,from,to);}
    private String bucket(Instant i,String interval){ZonedDateTime z=i.atZone(ZoneOffset.UTC);return "day".equalsIgnoreCase(interval)?z.toLocalDate().toString():z.withMinute(0).withSecond(0).withNano(0).toString();}
}

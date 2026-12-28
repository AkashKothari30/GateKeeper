package com.gatekeeper.SmartGatewayService.service;

import com.gatekeeper.SmartGatewayService.dto.responseDto.GatewayRoute;
import com.gatekeeper.SmartGatewayService.model.CompiledRoute;
import org.springframework.http.server.PathContainer;
import org.springframework.stereotype.Service;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class RouteRegistry {

    private final PathPatternParser parser = new PathPatternParser();

    private final AtomicReference<List<CompiledRoute>> routes =
            new AtomicReference<List<CompiledRoute>>(Collections.<CompiledRoute>emptyList());

    public void replaceAll(List<GatewayRoute> gatewayRoutes) {
        List<CompiledRoute> compiledRoutes = new ArrayList<CompiledRoute>();

        if(gatewayRoutes != null) {
            for(GatewayRoute route : gatewayRoutes) {
                if (route == null || !route.isActive() || route.getPathPattern() == null || route.getTargetBaseUrl() == null) continue;
                PathPattern pattern = parser.parse(route.getPathPattern());

                compiledRoutes.add(new CompiledRoute(route, pattern,
                        sourcePrefix(route.getPathPattern())));
            }
        }

        Collections.sort(compiledRoutes, new Comparator<CompiledRoute>() {
            @Override
            public int compare(CompiledRoute first, CompiledRoute second) {
                return PathPattern.SPECIFICITY_COMPARATOR.compare(
                        first.getPathPattern(), second.getPathPattern());
            }
        });

        routes.set(Collections.unmodifiableList(compiledRoutes));
    }

    public Optional<CompiledRoute> find(String requestPath) {
        PathContainer path = PathContainer.parsePath(requestPath);

        for(CompiledRoute route : routes.get()) {
            if(route.getPathPattern().matches(path)) {
                return Optional.of(route);
            }
        }
        return Optional.empty();
    }

    private String sourcePrefix(String pathPattern) {
        String[] segments = pathPattern.split("/");
        StringBuilder prefix = new StringBuilder();
        for (String segment : segments) {
            if (segment.isBlank()) continue;
            if (segment.contains("{") || segment.contains("*") || segment.contains("}")) break;
            prefix.append('/').append(segment);
        }
        return prefix.length() == 0 ? "" : prefix.toString();
    }
}
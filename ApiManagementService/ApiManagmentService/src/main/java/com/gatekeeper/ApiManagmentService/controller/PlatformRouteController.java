package com.gatekeeper.ApiManagmentService.controller;



import com.gatekeeper.ApiManagmentService.dto.responseDto.RouteResponse;
import com.gatekeeper.ApiManagmentService.service.RouteService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/platform/routes")
public class PlatformRouteController {

    private final RouteService routeService;

    public PlatformRouteController(RouteService routeService) {
        this.routeService = routeService;
    }

    @GetMapping
    public ResponseEntity<List<RouteResponse>> findAll() {
        return ResponseEntity.ok(routeService.findAllForPlatform());
    }
}
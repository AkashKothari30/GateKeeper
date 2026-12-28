package com.gatekeeper.SmartGatewayService.controller;

import com.gatekeeper.SmartGatewayService.service.GatewayService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GatewayRequestController {
    private final GatewayService gatewayService;
    public GatewayRequestController(GatewayService gatewayService) { this.gatewayService=gatewayService; }
    @RequestMapping("/**")
    public ResponseEntity<byte[]> proxy(HttpServletRequest request) { return gatewayService.handle(request); }
}

package com.rideiq.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.rideiq.dto.ApiResponse;
import com.rideiq.security.SecurityUtils;
import com.rideiq.service.DashboardService;

/**
 * Aggregated real-database dashboard statistics and chart series endpoint.
 */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final SecurityUtils securityUtils;
    private final DashboardService dashboardService;

    public DashboardController(SecurityUtils securityUtils, DashboardService dashboardService) {
        this.securityUtils = securityUtils;
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDashboard() {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(dashboardService.getDashboard(userId)));
    }
}

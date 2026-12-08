package com.rideiq.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.rideiq.dto.ApiResponse;

/**
 * Lightweight health-check endpoint verifying application and JDBC database readiness.
 */
@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final JdbcTemplate jdbcTemplate;

    public HealthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> health() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("application", "RideIQ");
        try {
            Integer probe = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            boolean dbUp = probe != null && probe == 1;
            status.put("database", dbUp ? "UP" : "DOWN");
            if (!dbUp) {
                return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                        .body(new ApiResponse<>(false, "Database connectivity check failed.", status));
            }
            return ResponseEntity.ok(ApiResponse.ok("RideIQ service is healthy.", status));
        } catch (Exception ex) {
            status.put("database", "DOWN");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(new ApiResponse<>(false, "Database is unreachable.", status));
        }
    }
}

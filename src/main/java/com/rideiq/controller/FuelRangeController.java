package com.rideiq.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.rideiq.dto.ApiResponse;
import com.rideiq.dto.ToolsDTOs;
import com.rideiq.security.SecurityUtils;
import com.rideiq.service.FuelRangeService;

import jakarta.validation.Valid;

/**
 * Estimated remaining driving range & reserve buffer endpoint.
 */
@RestController
@RequestMapping("/api/range")
public class FuelRangeController {

    private final SecurityUtils securityUtils;
    private final FuelRangeService fuelRangeService;

    public FuelRangeController(SecurityUtils securityUtils, FuelRangeService fuelRangeService) {
        this.securityUtils = securityUtils;
        this.fuelRangeService = fuelRangeService;
    }

    @PostMapping("/estimate")
    public ResponseEntity<ApiResponse<ToolsDTOs.FuelRangeResponse>> estimate(
            @Valid @RequestBody ToolsDTOs.FuelRangeRequest req) {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(fuelRangeService.estimate(userId, req)));
    }
}

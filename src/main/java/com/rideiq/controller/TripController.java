package com.rideiq.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.rideiq.dto.ApiResponse;
import com.rideiq.dto.ToolsDTOs;
import com.rideiq.model.TripEstimate;
import com.rideiq.security.SecurityUtils;
import com.rideiq.service.TripCalculatorService;

import jakarta.validation.Valid;

/**
 * Trip fuel & expense estimation and saved trip history endpoints.
 */
@RestController
@RequestMapping("/api/trips")
public class TripController {

    private final SecurityUtils securityUtils;
    private final TripCalculatorService tripCalculatorService;

    public TripController(SecurityUtils securityUtils, TripCalculatorService tripCalculatorService) {
        this.securityUtils = securityUtils;
        this.tripCalculatorService = tripCalculatorService;
    }

    @PostMapping("/calculate")
    public ResponseEntity<ApiResponse<ToolsDTOs.TripCalculationResponse>> calculate(
            @Valid @RequestBody ToolsDTOs.TripCalculationRequest req) {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok("Trip estimate computed.", tripCalculatorService.calculate(userId, req)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<TripEstimate>>> listHistory() {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(tripCalculatorService.listHistory(userId)));
    }

    @DeleteMapping("/{tripId}")
    public ResponseEntity<ApiResponse<Void>> deleteTrip(@PathVariable Long tripId) {
        Long userId = securityUtils.requireCurrentUserId();
        tripCalculatorService.deleteTrip(userId, tripId);
        return ResponseEntity.ok(ApiResponse.ok("Trip estimate deleted.", null));
    }
}

package com.rideiq.controller;

import java.time.LocalDate;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.rideiq.dto.ApiResponse;
import com.rideiq.security.SecurityUtils;
import com.rideiq.service.FuelPriceService;

/**
 * Historical station fuel price comparison based on the user's recorded fuel logs.
 */
@RestController
@RequestMapping("/api/fuel-prices")
public class FuelPriceController {

    private final SecurityUtils securityUtils;
    private final FuelPriceService fuelPriceService;

    public FuelPriceController(SecurityUtils securityUtils, FuelPriceService fuelPriceService) {
        this.securityUtils = securityUtils;
        this.fuelPriceService = fuelPriceService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> compare(
            @RequestParam(required = false) String fuelType,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(
                fuelPriceService.comparePrices(userId, fuelType, location, fromDate, toDate)));
    }
}

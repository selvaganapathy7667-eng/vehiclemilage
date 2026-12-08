package com.rideiq.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.rideiq.dto.ApiResponse;
import com.rideiq.dto.VehicleDTOs;
import com.rideiq.security.SecurityUtils;
import com.rideiq.service.VehicleService;

import jakarta.validation.Valid;

/**
 * Vehicle garage CRUD and telemetry card endpoints scoped to the authenticated user.
 */
@RestController
@RequestMapping("/api/vehicles")
public class VehicleController {

    private final SecurityUtils securityUtils;
    private final VehicleService vehicleService;

    public VehicleController(SecurityUtils securityUtils, VehicleService vehicleService) {
        this.securityUtils = securityUtils;
        this.vehicleService = vehicleService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<VehicleDTOs.VehicleCardResponse>>> listVehicles(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String vehicleType,
            @RequestParam(required = false) String fuelType) {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(vehicleService.listVehicles(userId, search, vehicleType, fuelType)));
    }

    @GetMapping("/{vehicleId}")
    public ResponseEntity<ApiResponse<VehicleDTOs.VehicleCardResponse>> getVehicle(@PathVariable Long vehicleId) {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(vehicleService.getVehicleCard(userId, vehicleId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<VehicleDTOs.VehicleCardResponse>> createVehicle(
            @Valid @RequestBody VehicleDTOs.VehicleRequest req) {
        Long userId = securityUtils.requireCurrentUserId();
        VehicleDTOs.VehicleCardResponse created = vehicleService.createVehicle(userId, req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Vehicle added to your garage.", created));
    }

    @PutMapping("/{vehicleId}")
    public ResponseEntity<ApiResponse<VehicleDTOs.VehicleCardResponse>> updateVehicle(
            @PathVariable Long vehicleId,
            @Valid @RequestBody VehicleDTOs.VehicleRequest req) {
        Long userId = securityUtils.requireCurrentUserId();
        VehicleDTOs.VehicleCardResponse updated = vehicleService.updateVehicle(userId, vehicleId, req);
        return ResponseEntity.ok(ApiResponse.ok("Vehicle updated.", updated));
    }

    @DeleteMapping("/{vehicleId}")
    public ResponseEntity<ApiResponse<Void>> deleteVehicle(@PathVariable Long vehicleId) {
        Long userId = securityUtils.requireCurrentUserId();
        vehicleService.deleteVehicle(userId, vehicleId);
        return ResponseEntity.ok(ApiResponse.ok("Vehicle removed from garage.", null));
    }
}

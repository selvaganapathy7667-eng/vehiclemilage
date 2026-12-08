package com.rideiq.controller;

import java.util.Map;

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
import com.rideiq.dto.ToolsDTOs;
import com.rideiq.model.MaintenanceRecord;
import com.rideiq.model.MaintenanceSchedule;
import com.rideiq.security.SecurityUtils;
import com.rideiq.service.MaintenanceService;

import jakarta.validation.Valid;

/**
 * Maintenance service records, completion actions, and recurring schedule
 * intervals.
 */
@RestController
@RequestMapping("/api/maintenance")
public class MaintenanceController {

    private final SecurityUtils securityUtils;
    private final MaintenanceService maintenanceService;

    public MaintenanceController(SecurityUtils securityUtils, MaintenanceService maintenanceService) {
        this.securityUtils = securityUtils;
        this.maintenanceService = maintenanceService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> getOverview(
            @RequestParam(required = false) Long vehicleId) {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(maintenanceService.getMaintenanceOverview(userId, vehicleId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<MaintenanceRecord>> create(
            @Valid @RequestBody ToolsDTOs.MaintenanceRequest req) {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Maintenance record saved.", maintenanceService.create(userId, req)));
    }

    @PutMapping("/{maintenanceId}")
    public ResponseEntity<ApiResponse<MaintenanceRecord>> update(
            @PathVariable Long maintenanceId,
            @Valid @RequestBody ToolsDTOs.MaintenanceRequest req) {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(
                ApiResponse.ok("Maintenance record updated.", maintenanceService.update(userId, maintenanceId, req)));
    }

    @PostMapping("/{maintenanceId}/complete")
    public ResponseEntity<ApiResponse<MaintenanceRecord>> markCompleted(@PathVariable Long maintenanceId) {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok("Maintenance marked completed.",
                maintenanceService.markCompleted(userId, maintenanceId)));
    }

    @DeleteMapping("/{maintenanceId}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long maintenanceId) {
        Long userId = securityUtils.requireCurrentUserId();
        maintenanceService.delete(userId, maintenanceId);
        return ResponseEntity.ok(ApiResponse.ok("Maintenance record deleted.", null));
    }

    @PostMapping("/schedules")
    public ResponseEntity<ApiResponse<MaintenanceSchedule>> saveSchedule(
            @Valid @RequestBody ToolsDTOs.MaintenanceScheduleRequest req) {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity
                .ok(ApiResponse.ok("Service interval schedule saved.", maintenanceService.saveSchedule(userId, req)));
    }

    @DeleteMapping("/schedules/{scheduleId}")
    public ResponseEntity<ApiResponse<Void>> deleteSchedule(@PathVariable Long scheduleId) {
        Long userId = securityUtils.requireCurrentUserId();
        maintenanceService.deleteSchedule(userId, scheduleId);
        return ResponseEntity.ok(ApiResponse.ok("Service interval schedule deleted.", null));
    }
}

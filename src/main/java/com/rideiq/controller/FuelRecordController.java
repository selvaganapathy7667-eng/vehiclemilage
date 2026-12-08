package com.rideiq.controller;

import java.time.LocalDate;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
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
import com.rideiq.dto.FuelDTOs;
import com.rideiq.security.SecurityUtils;
import com.rideiq.service.FuelRecordService;
import com.rideiq.service.MileageService;

import jakarta.validation.Valid;

/**
 * Fuel refill CRUD and full-tank / partial-refill mileage analytics endpoints.
 */
@RestController
@RequestMapping("/api")
public class FuelRecordController {

    private final SecurityUtils securityUtils;
    private final FuelRecordService fuelRecordService;
    private final MileageService mileageService;

    public FuelRecordController(
            SecurityUtils securityUtils,
            FuelRecordService fuelRecordService,
            MileageService mileageService) {
        this.securityUtils = securityUtils;
        this.fuelRecordService = fuelRecordService;
        this.mileageService = mileageService;
    }

    @GetMapping("/fuel")
    public ResponseEntity<ApiResponse<FuelDTOs.PagedFuelResponse>> listRecords(
            @RequestParam(required = false) Long vehicleId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "refill_date") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(
                fuelRecordService.listRecords(userId, vehicleId, fromDate, toDate, search, sortBy, sortDir, page, size)));
    }

    @GetMapping("/fuel/{recordId}")
    public ResponseEntity<ApiResponse<FuelDTOs.FuelRecordResponse>> getRecord(@PathVariable Long recordId) {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(fuelRecordService.getRecord(userId, recordId)));
    }

    @PostMapping("/fuel")
    public ResponseEntity<ApiResponse<FuelDTOs.FuelRecordResponse>> createRecord(
            @Valid @RequestBody FuelDTOs.FuelRecordRequest req) {
        Long userId = securityUtils.requireCurrentUserId();
        FuelDTOs.FuelRecordResponse created = fuelRecordService.createRecord(userId, req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Fuel record logged successfully.", created));
    }

    @PutMapping("/fuel/{recordId}")
    public ResponseEntity<ApiResponse<FuelDTOs.FuelRecordResponse>> updateRecord(
            @PathVariable Long recordId,
            @Valid @RequestBody FuelDTOs.FuelRecordRequest req) {
        Long userId = securityUtils.requireCurrentUserId();
        FuelDTOs.FuelRecordResponse updated = fuelRecordService.updateRecord(userId, recordId, req);
        return ResponseEntity.ok(ApiResponse.ok("Fuel record updated successfully.", updated));
    }

    @DeleteMapping("/fuel/{recordId}")
    public ResponseEntity<ApiResponse<Void>> deleteRecord(@PathVariable Long recordId) {
        Long userId = securityUtils.requireCurrentUserId();
        fuelRecordService.deleteRecord(userId, recordId);
        return ResponseEntity.ok(ApiResponse.ok("Fuel record deleted.", null));
    }

    @GetMapping("/mileage")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getMileageAnalytics(
            @RequestParam(required = false) Long vehicleId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(mileageService.getAnalytics(userId, vehicleId, fromDate, toDate)));
    }
}

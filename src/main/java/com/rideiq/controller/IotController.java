package com.rideiq.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.rideiq.dto.ApiResponse;
import com.rideiq.dto.IotDTOs;
import com.rideiq.model.IoTReading;
import com.rideiq.security.SecurityUtils;
import com.rideiq.service.IotService;

import jakarta.validation.Valid;

/**
 * ESP32 IoT telemetry ingestion, device registration, live status, and simulation endpoints.
 */
@RestController
@RequestMapping("/api/iot")
public class IotController {

    private final SecurityUtils securityUtils;
    private final IotService iotService;

    public IotController(SecurityUtils securityUtils, IotService iotService) {
        this.securityUtils = securityUtils;
        this.iotService = iotService;
    }

    @PostMapping("/readings")
    public ResponseEntity<ApiResponse<Map<String, Object>>> ingestReading(
            @RequestHeader(value = "X-Device-Id", required = false) String deviceId,
            @RequestHeader(value = "X-Device-Key", required = false) String deviceKey,
            @Valid @RequestBody IotDTOs.SensorReadingRequest req) {
        Map<String, Object> result = iotService.ingestDeviceReading(deviceId, deviceKey, req);
        return ResponseEntity.ok(ApiResponse.ok("Telemetry reading processed.", result));
    }

    @GetMapping("/latest")
    public ResponseEntity<ApiResponse<Map<String, Object>>> latest(
            @RequestParam(required = false) Long vehicleId,
            @RequestParam(defaultValue = "false") boolean includeSimulated) {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(iotService.getLatestTelemetry(userId, vehicleId, includeSimulated)));
    }

    @GetMapping("/history")
    public ResponseEntity<ApiResponse<List<IoTReading>>> history(
            @RequestParam(required = false) Long vehicleId,
            @RequestParam(defaultValue = "false") boolean includeSimulated) {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(iotService.getHistory(userId, vehicleId, includeSimulated)));
    }

    @GetMapping("/device-status")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> deviceStatus() {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(iotService.getDeviceStatus(userId)));
    }

    @PostMapping("/devices")
    public ResponseEntity<ApiResponse<Map<String, Object>>> registerDevice(
            @Valid @RequestBody IotDTOs.RegisterDeviceRequest req) {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("IoT device registered. Save the deviceSecret now—it is shown only once.",
                        iotService.registerDevice(userId, req)));
    }

    @PostMapping("/simulate")
    public ResponseEntity<ApiResponse<Map<String, Object>>> simulate(
            @Valid @RequestBody IotDTOs.SimulateRequest req) {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok("Simulated reading recorded.", iotService.recordSimulatedReading(userId, req)));
    }

    @DeleteMapping("/simulate")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> resetSimulation() {
        Long userId = securityUtils.requireCurrentUserId();
        int removed = iotService.resetSimulation(userId);
        return ResponseEntity.ok(ApiResponse.ok("Simulated readings cleared.", Map.of("removed", removed)));
    }
}

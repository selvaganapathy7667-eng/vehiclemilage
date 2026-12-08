package com.rideiq.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.rideiq.analytics.ExpensePredictor;
import com.rideiq.dto.ApiResponse;
import com.rideiq.security.SecurityUtils;
import com.rideiq.service.EfficiencyScoreService;
import com.rideiq.service.EmissionService;
import com.rideiq.service.MileageService;
import com.rideiq.service.PredictionService;

/**
 * Intelligent analytics endpoints: efficiency scores, mileage drop detection,
 * statistical expense forecasting, and estimated CO2 emissions.
 */
@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final SecurityUtils securityUtils;
    private final EfficiencyScoreService efficiencyScoreService;
    private final PredictionService predictionService;
    private final EmissionService emissionService;
    private final MileageService mileageService;

    public AnalyticsController(
            SecurityUtils securityUtils,
            EfficiencyScoreService efficiencyScoreService,
            PredictionService predictionService,
            EmissionService emissionService,
            MileageService mileageService) {
        this.securityUtils = securityUtils;
        this.efficiencyScoreService = efficiencyScoreService;
        this.predictionService = predictionService;
        this.emissionService = emissionService;
        this.mileageService = mileageService;
    }

    @GetMapping("/efficiency")
    public ResponseEntity<ApiResponse<Map<String, Object>>> efficiency(
            @RequestParam(required = false) Long vehicleId) {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(efficiencyScoreService.getEfficiencyScores(userId, vehicleId)));
    }

    @GetMapping("/prediction")
    public ResponseEntity<ApiResponse<ExpensePredictor.PredictionResult>> prediction(
            @RequestParam(required = false) Long vehicleId) {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(predictionService.predictNextMonth(userId, vehicleId)));
    }

    @GetMapping("/emissions")
    public ResponseEntity<ApiResponse<Map<String, Object>>> emissions(
            @RequestParam(required = false) Long vehicleId) {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(emissionService.getEmissionsReport(userId, vehicleId)));
    }

    @GetMapping("/mileage-drops")
    public ResponseEntity<ApiResponse<Map<String, Object>>> mileageDrops(
            @RequestParam(required = false) Long vehicleId) {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(mileageService.getAnalytics(userId, vehicleId, null, null)));
    }
}

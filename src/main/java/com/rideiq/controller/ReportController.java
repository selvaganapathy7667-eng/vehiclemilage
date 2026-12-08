package com.rideiq.controller;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.rideiq.dto.ApiResponse;
import com.rideiq.security.SecurityUtils;
import com.rideiq.service.ReportService;

/**
 * Structured report preview (for printable PDF views) and formula-safe CSV exports.
 */
@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final SecurityUtils securityUtils;
    private final ReportService reportService;

    public ReportController(SecurityUtils securityUtils, ReportService reportService) {
        this.securityUtils = securityUtils;
        this.reportService = reportService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> buildReport(
            @RequestParam(defaultValue = "fuel-history") String type,
            @RequestParam(required = false) Long vehicleId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(reportService.buildReport(userId, type, vehicleId, fromDate, toDate)));
    }

    @GetMapping("/csv")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam(defaultValue = "fuel-history") String type,
            @RequestParam(required = false) Long vehicleId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        Long userId = securityUtils.requireCurrentUserId();
        String csv = reportService.exportCsv(userId, type, vehicleId, fromDate, toDate);
        String safeType = type.replaceAll("[^a-zA-Z0-9_-]", "");
        if (safeType.isBlank()) safeType = "report";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "csv", StandardCharsets.UTF_8));
        headers.setContentDisposition(ContentDisposition.attachment().filename("rideiq-" + safeType + ".csv").build());

        return ResponseEntity.ok()
                .headers(headers)
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }
}

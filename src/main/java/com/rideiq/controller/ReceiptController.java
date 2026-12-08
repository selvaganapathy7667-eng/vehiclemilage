package com.rideiq.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.rideiq.dto.ApiResponse;
import com.rideiq.model.ReceiptUpload;
import com.rideiq.security.SecurityUtils;
import com.rideiq.service.ReceiptService;

/**
 * Receipt upload, SHA-256 duplicate detection, and Tesseract.js OCR parsing persistence.
 */
@RestController
@RequestMapping("/api/receipts")
public class ReceiptController {

    private final SecurityUtils securityUtils;
    private final ReceiptService receiptService;

    public ReceiptController(SecurityUtils securityUtils, ReceiptService receiptService) {
        this.securityUtils = securityUtils;
        this.receiptService = receiptService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ReceiptUpload>>> listRecent() {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(receiptService.listRecent(userId)));
    }

    @PostMapping(value = "/scan", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<Map<String, Object>>> scanAndStore(
            @RequestPart("file") MultipartFile file,
            @RequestParam(required = false) Long vehicleId,
            @RequestParam(required = false) String extractedText,
            @RequestParam(required = false) String station,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) BigDecimal quantity,
            @RequestParam(required = false) BigDecimal price,
            @RequestParam(required = false) BigDecimal total) {
        Long userId = securityUtils.requireCurrentUserId();
        Map<String, Object> result = receiptService.processUploadAndParse(
                userId, file, vehicleId, extractedText, station, date, quantity, price, total);
        return ResponseEntity.ok(ApiResponse.ok("Receipt scanned and stored securely.", result));
    }
}

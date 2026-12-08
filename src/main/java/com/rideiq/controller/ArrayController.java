package com.rideiq.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.rideiq.dto.ApiResponse;
import com.rideiq.security.SecurityUtils;
import com.rideiq.service.ArrayInspectorService;

/**
 * Exposes user-scoped native array metrics & indexed slot snapshots for the Array Operations page.
 */
@RestController
@RequestMapping("/api/arrays")
public class ArrayController {

    private final SecurityUtils securityUtils;
    private final ArrayInspectorService arrayInspectorService;

    public ArrayController(SecurityUtils securityUtils, ArrayInspectorService arrayInspectorService) {
        this.securityUtils = securityUtils;
        this.arrayInspectorService = arrayInspectorService;
    }

    @GetMapping("/snapshot")
    public ResponseEntity<ApiResponse<Map<String, Object>>> snapshot() {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(arrayInspectorService.getUserArraySnapshot(userId)));
    }
}

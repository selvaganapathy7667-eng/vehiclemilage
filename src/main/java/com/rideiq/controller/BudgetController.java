package com.rideiq.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.rideiq.dto.ApiResponse;
import com.rideiq.dto.ToolsDTOs;
import com.rideiq.model.Budget;
import com.rideiq.security.SecurityUtils;
import com.rideiq.service.BudgetService;

import jakarta.validation.Valid;

/**
 * Monthly fuel budget tracking and threshold alert endpoints.
 */
@RestController
@RequestMapping("/api/budgets")
public class BudgetController {

    private final SecurityUtils securityUtils;
    private final BudgetService budgetService;

    public BudgetController(SecurityUtils securityUtils, BudgetService budgetService) {
        this.securityUtils = securityUtils;
        this.budgetService = budgetService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> getSummary(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year) {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(budgetService.getBudgetSummary(userId, month, year)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Budget>> saveBudget(@Valid @RequestBody ToolsDTOs.BudgetRequest req) {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok("Monthly budget saved.", budgetService.saveBudget(userId, req)));
    }

    @DeleteMapping("/{budgetId}")
    public ResponseEntity<ApiResponse<Void>> deleteBudget(@PathVariable Long budgetId) {
        Long userId = securityUtils.requireCurrentUserId();
        budgetService.deleteBudget(userId, budgetId);
        return ResponseEntity.ok(ApiResponse.ok("Budget removed.", null));
    }
}

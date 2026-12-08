package com.rideiq.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.rideiq.dto.ApiResponse;
import com.rideiq.exception.BadRequestException;
import com.rideiq.model.AssistantHistory;
import com.rideiq.security.SecurityUtils;
import com.rideiq.service.AssistantService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Rule-based deterministic RideIQ Vehicle Assistant endpoints.
 */
@RestController
@RequestMapping("/api/assistant")
public class AssistantController {

    public static class AskRequest {
        @NotBlank(message = "Please enter a question for the RideIQ assistant.")
        @Size(max = 1000)
        private String message;

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }

    private final SecurityUtils securityUtils;
    private final AssistantService assistantService;

    public AssistantController(SecurityUtils securityUtils, AssistantService assistantService) {
        this.securityUtils = securityUtils;
        this.assistantService = assistantService;
    }

    @GetMapping("/history")
    public ResponseEntity<ApiResponse<List<AssistantHistory>>> history() {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(assistantService.getHistory(userId)));
    }

    @PostMapping("/ask")
    public ResponseEntity<ApiResponse<Map<String, Object>>> ask(@Valid @RequestBody AskRequest req) {
        if (req.getMessage() == null || req.getMessage().isBlank()) {
            throw new BadRequestException("Message cannot be empty.");
        }
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(assistantService.ask(userId, req.getMessage())));
    }

    @DeleteMapping("/history")
    public ResponseEntity<ApiResponse<Void>> clearHistory() {
        Long userId = securityUtils.requireCurrentUserId();
        assistantService.clearHistory(userId);
        return ResponseEntity.ok(ApiResponse.ok("Assistant history cleared.", null));
    }
}

package com.rideiq.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.rideiq.dto.ApiResponse;
import com.rideiq.security.SecurityUtils;
import com.rideiq.service.NotificationService;

/**
 * User-scoped notification centre endpoints.
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final SecurityUtils securityUtils;
    private final NotificationService notificationService;

    public NotificationController(SecurityUtils securityUtils, NotificationService notificationService) {
        this.securityUtils = securityUtils;
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> list() {
        Long userId = securityUtils.requireCurrentUserId();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("items", notificationService.listForUser(userId));
        out.put("unreadCount", notificationService.unreadCount(userId));
        return ResponseEntity.ok(ApiResponse.ok(out));
    }

    @PostMapping("/{notificationId}/read")
    public ResponseEntity<ApiResponse<Void>> markRead(@PathVariable Long notificationId) {
        Long userId = securityUtils.requireCurrentUserId();
        notificationService.markAsRead(userId, notificationId);
        return ResponseEntity.ok(ApiResponse.ok("Notification marked as read.", null));
    }

    @PostMapping("/read-all")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> markAllRead() {
        Long userId = securityUtils.requireCurrentUserId();
        int count = notificationService.markAllAsRead(userId);
        return ResponseEntity.ok(ApiResponse.ok("All notifications marked as read.", Map.of("updated", count)));
    }

    @DeleteMapping("/{notificationId}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long notificationId) {
        Long userId = securityUtils.requireCurrentUserId();
        notificationService.delete(userId, notificationId);
        return ResponseEntity.ok(ApiResponse.ok("Notification deleted.", null));
    }
}

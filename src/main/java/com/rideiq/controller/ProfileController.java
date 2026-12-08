package com.rideiq.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.rideiq.dto.ApiResponse;
import com.rideiq.dto.AuthDTOs;
import com.rideiq.model.UserPreference;
import com.rideiq.security.SecurityUtils;
import com.rideiq.service.PreferenceService;
import com.rideiq.service.ProfileService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/**
 * User profile, password, account deletion, and UI/analytics preference endpoints.
 */
@RestController
@RequestMapping("/api")
public class ProfileController {

    private final SecurityUtils securityUtils;
    private final ProfileService profileService;
    private final PreferenceService preferenceService;

    public ProfileController(
            SecurityUtils securityUtils,
            ProfileService profileService,
            PreferenceService preferenceService) {
        this.securityUtils = securityUtils;
        this.profileService = profileService;
        this.preferenceService = preferenceService;
    }

    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<AuthDTOs.UserProfileResponse>> getProfile() {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(profileService.getProfile(userId)));
    }

    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<AuthDTOs.UserProfileResponse>> updateProfile(
            @Valid @RequestBody AuthDTOs.ProfileUpdateRequest req) {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok("Profile updated successfully.", profileService.updateProfile(userId, req)));
    }

    @PutMapping("/profile/password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @Valid @RequestBody AuthDTOs.ChangePasswordRequest req) {
        Long userId = securityUtils.requireCurrentUserId();
        profileService.changePassword(userId, req);
        return ResponseEntity.ok(ApiResponse.ok("Password changed successfully.", null));
    }

    @DeleteMapping("/profile")
    public ResponseEntity<ApiResponse<Void>> deleteAccount(
            @Valid @RequestBody AuthDTOs.DeleteAccountRequest req,
            HttpServletRequest httpReq) {
        Long userId = securityUtils.requireCurrentUserId();
        profileService.deleteAccount(userId, req, httpReq);
        return ResponseEntity.ok(ApiResponse.ok("Account permanently deleted.", null));
    }

    @GetMapping("/preferences")
    public ResponseEntity<ApiResponse<UserPreference>> getPreferences() {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(preferenceService.getPreferences(userId)));
    }

    @PutMapping("/preferences")
    public ResponseEntity<ApiResponse<UserPreference>> updatePreferences(
            @Valid @RequestBody AuthDTOs.PreferenceRequest req) {
        Long userId = securityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok("Preferences updated.", preferenceService.updatePreferences(userId, req)));
    }
}

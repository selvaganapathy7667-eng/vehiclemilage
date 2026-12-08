package com.rideiq.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.rideiq.dto.ApiResponse;
import com.rideiq.dto.AuthDTOs;
import com.rideiq.security.UserPrincipal;
import com.rideiq.service.AuthenticationService;
import com.rideiq.service.ProfileService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/**
 * Authentication, CSRF bootstrap, and session status endpoints.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationService authenticationService;
    private final ProfileService profileService;

    public AuthController(AuthenticationService authenticationService, ProfileService profileService) {
        this.authenticationService = authenticationService;
        this.profileService = profileService;
    }

    @GetMapping("/csrf")
    public ResponseEntity<ApiResponse<Map<String, String>>> csrf(CsrfToken csrfToken) {
        Map<String, String> payload = new LinkedHashMap<>();
        payload.put("token", csrfToken.getToken());
        payload.put("headerName", csrfToken.getHeaderName());
        payload.put("parameterName", csrfToken.getParameterName());
        return ResponseEntity.ok(ApiResponse.ok("CSRF token ready.", payload));
    }

    @GetMapping("/session")
    public ResponseEntity<ApiResponse<Map<String, Object>>> session() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Map<String, Object> payload = new LinkedHashMap<>();
        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof UserPrincipal principal) {
            payload.put("authenticated", true);
            payload.put("user", profileService.getProfile(principal.getUserId()));
        } else {
            payload.put("authenticated", false);
            payload.put("user", null);
        }
        return ResponseEntity.ok(ApiResponse.ok(payload));
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthDTOs.UserProfileResponse>> register(
            @Valid @RequestBody AuthDTOs.RegisterRequest req,
            HttpServletRequest httpReq) {
        AuthDTOs.UserProfileResponse profile = authenticationService.register(req, httpReq);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Account registered successfully.", profile));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthDTOs.UserProfileResponse>> login(
            @Valid @RequestBody AuthDTOs.LoginRequest req,
            HttpServletRequest httpReq) {
        AuthDTOs.UserProfileResponse profile = authenticationService.login(req, httpReq);
        return ResponseEntity.ok(ApiResponse.ok("Login successful.", profile));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletRequest httpReq) {
        authenticationService.logout(httpReq);
        return ResponseEntity.ok(ApiResponse.ok("Logged out successfully.", null));
    }
}

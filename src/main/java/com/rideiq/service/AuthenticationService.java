package com.rideiq.service;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.rideiq.dao.UserDao;
import com.rideiq.dao.UserPreferenceDao;
import com.rideiq.dto.AuthDTOs;
import com.rideiq.exception.DuplicateResourceException;
import com.rideiq.exception.RateLimitException;
import com.rideiq.model.User;
import com.rideiq.security.LoginRateLimiter;
import com.rideiq.security.UserPrincipal;
import com.rideiq.validation.InputSanitizer;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@Service
public class AuthenticationService {

    private final UserDao userDao;
    private final UserPreferenceDao preferenceDao;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final LoginRateLimiter rateLimiter;
    private final NotificationService notificationService;

    public AuthenticationService(
            UserDao userDao,
            UserPreferenceDao preferenceDao,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            LoginRateLimiter rateLimiter,
            NotificationService notificationService) {
        this.userDao = userDao;
        this.preferenceDao = preferenceDao;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.rateLimiter = rateLimiter;
        this.notificationService = notificationService;
    }

    @Transactional
    public AuthDTOs.UserProfileResponse register(AuthDTOs.RegisterRequest req, HttpServletRequest httpReq) {
        String email = InputSanitizer.normalizeEmail(req.getEmail());
        if (userDao.existsByEmail(email)) {
            throw new DuplicateResourceException("An account with this email already exists.");
        }

        User user = new User();
        user.setFullName(InputSanitizer.cleanAndCap(req.getFullName(), 120));
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user.setPhone(InputSanitizer.cleanAndCap(req.getPhone(), 30));
        user.setCity(InputSanitizer.cleanAndCap(req.getCity(), 80));

        User created = userDao.create(user);
        preferenceDao.getOrCreateDefault(created.getUserId());

        // Establish authenticated session immediately after registration
        authenticateSession(email, req.getPassword(), httpReq);

        notificationService.notifyIfEnabled(
                created.getUserId(),
                null,
                "WELCOME",
                "Welcome to RideIQ",
                "Your RideIQ garage is ready. Add your first vehicle to begin tracking mileage and analytics.",
                "welcome-" + created.getUserId());

        return toProfileResponse(created);
    }

    public AuthDTOs.UserProfileResponse login(AuthDTOs.LoginRequest req, HttpServletRequest httpReq) {
        String email = InputSanitizer.normalizeEmail(req.getEmail());
        String clientIp = extractClientIp(httpReq);
        String rateKey = clientIp + "|" + email;

        if (rateLimiter.isBlocked(rateKey)) {
            throw new RateLimitException("Too many failed login attempts. Please wait 15 minutes before trying again.");
        }

        try {
            Authentication auth = authenticateSession(email, req.getPassword(), httpReq);
            rateLimiter.reset(rateKey);
            UserPrincipal principal = (UserPrincipal) auth.getPrincipal();
            User user = userDao.findById(principal.getUserId()).orElseThrow();
            return toProfileResponse(user);
        } catch (AuthenticationException ex) {
            rateLimiter.recordFailure(rateKey);
            throw ex;
        }
    }

    public void logout(HttpServletRequest httpReq) {
        HttpSession session = httpReq.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
    }

    private Authentication authenticateSession(String email, String rawPassword, HttpServletRequest httpReq) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, rawPassword));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        HttpSession session = httpReq.getSession(true);
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
        return auth;
    }

    private String extractClientIp(HttpServletRequest req) {
        String forwarded = req.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return req.getRemoteAddr() != null ? req.getRemoteAddr() : "unknown";
    }

    public static AuthDTOs.UserProfileResponse toProfileResponse(User u) {
        AuthDTOs.UserProfileResponse dto = new AuthDTOs.UserProfileResponse();
        dto.setUserId(u.getUserId());
        dto.setFullName(u.getFullName());
        dto.setEmail(u.getEmail());
        dto.setPhone(u.getPhone());
        dto.setCity(u.getCity());
        dto.setCreatedAt(u.getCreatedAt() != null ? u.getCreatedAt().toString() : null);
        return dto;
    }
}

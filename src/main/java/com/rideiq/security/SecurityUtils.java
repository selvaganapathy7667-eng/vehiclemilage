package com.rideiq.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.rideiq.exception.BadRequestException;

/**
 * Helper to resolve the currently authenticated user's ID safely from Spring Security context.
 */
@Component
public class SecurityUtils {

    public Long requireCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserPrincipal principal)) {
            throw new BadRequestException("No authenticated user session found.");
        }
        return principal.getUserId();
    }

    public UserPrincipal requireCurrentPrincipal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserPrincipal principal)) {
            throw new BadRequestException("No authenticated user session found.");
        }
        return principal;
    }
}

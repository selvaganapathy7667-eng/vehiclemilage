package com.rideiq.service;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.rideiq.dao.UserDao;
import com.rideiq.dto.AuthDTOs;
import com.rideiq.exception.BadRequestException;
import com.rideiq.exception.ResourceNotFoundException;
import com.rideiq.model.User;
import com.rideiq.validation.InputSanitizer;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@Service
public class ProfileService {

    private final UserDao userDao;
    private final PasswordEncoder passwordEncoder;

    public ProfileService(UserDao userDao, PasswordEncoder passwordEncoder) {
        this.userDao = userDao;
        this.passwordEncoder = passwordEncoder;
    }

    public AuthDTOs.UserProfileResponse getProfile(Long userId) {
        User user = userDao.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        return AuthenticationService.toProfileResponse(user);
    }

    @Transactional
    public AuthDTOs.UserProfileResponse updateProfile(Long userId, AuthDTOs.ProfileUpdateRequest req) {
        String fullName = InputSanitizer.cleanAndCap(req.getFullName(), 120);
        String phone = InputSanitizer.cleanAndCap(req.getPhone(), 30);
        String city = InputSanitizer.cleanAndCap(req.getCity(), 80);
        userDao.updateProfile(userId, fullName, phone, city);
        return getProfile(userId);
    }

    @Transactional
    public void changePassword(Long userId, AuthDTOs.ChangePasswordRequest req) {
        User user = userDao.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        if (!passwordEncoder.matches(req.getCurrentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect.");
        }
        if (passwordEncoder.matches(req.getNewPassword(), user.getPasswordHash())) {
            throw new BadRequestException("New password must be different from your current password.");
        }
        userDao.updatePassword(userId, passwordEncoder.encode(req.getNewPassword()));
    }

    @Transactional
    public void deleteAccount(Long userId, AuthDTOs.DeleteAccountRequest req, HttpServletRequest httpReq) {
        if (!"DELETE".equalsIgnoreCase(req.getConfirmation().trim())) {
            throw new BadRequestException("Please type DELETE to confirm account deletion.");
        }
        User user = userDao.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        if (!passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Incorrect password. Account deletion cancelled.");
        }
        userDao.deleteById(userId);
        HttpSession session = httpReq.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
    }
}

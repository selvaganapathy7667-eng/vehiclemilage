package com.rideiq.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDTOs {

    private AuthDTOs() {}

    public static class RegisterRequest {
        @NotBlank(message = "Full name is required.")
        @Size(min = 2, max = 100, message = "Full name must be between 2 and 100 characters.")
        private String fullName;

        @NotBlank(message = "Email is required.")
        @Email(message = "Please enter a valid email address.")
        @Size(max = 180)
        private String email;

        @NotBlank(message = "Password is required.")
        @Size(min = 8, max = 100, message = "Password must be at least 8 characters.")
        private String password;

        @Size(max = 30)
        private String phone;

        @Size(max = 80)
        private String city;

        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getCity() { return city; }
        public void setCity(String city) { this.city = city; }
    }

    public static class LoginRequest {
        @NotBlank(message = "Email is required.")
        @Email(message = "Please enter a valid email address.")
        private String email;

        @NotBlank(message = "Password is required.")
        private String password;

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    public static class ProfileUpdateRequest {
        @NotBlank(message = "Full name is required.")
        @Size(min = 2, max = 100)
        private String fullName;

        @Size(max = 30)
        private String phone;

        @Size(max = 80)
        private String city;

        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getCity() { return city; }
        public void setCity(String city) { this.city = city; }
    }

    public static class ChangePasswordRequest {
        @NotBlank(message = "Current password is required.")
        private String currentPassword;

        @NotBlank(message = "New password is required.")
        @Size(min = 8, max = 100, message = "New password must be at least 8 characters.")
        private String newPassword;

        public String getCurrentPassword() { return currentPassword; }
        public void setCurrentPassword(String currentPassword) { this.currentPassword = currentPassword; }
        public String getNewPassword() { return newPassword; }
        public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
    }

    public static class DeleteAccountRequest {
        @NotBlank(message = "Password confirmation is required.")
        private String password;

        @NotBlank(message = "Type DELETE to confirm account deletion.")
        private String confirmation;

        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getConfirmation() { return confirmation; }
        public void setConfirmation(String confirmation) { this.confirmation = confirmation; }
    }

    public static class UserProfileResponse {
        private Long userId;
        private String fullName;
        private String email;
        private String phone;
        private String city;
        private String createdAt;

        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getCity() { return city; }
        public void setCity(String city) { this.city = city; }
        public String getCreatedAt() { return createdAt; }
        public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    }

    public static class PreferenceRequest {
        private boolean animationEnabled = true;
        private boolean neonEnabled = true;
        private String accentColor = "BLUE";
        private String dateFormat = "dd-MM-yyyy";
        private Long defaultVehicleId;
        private boolean notificationEnabled = true;
        private boolean browserNotificationsEnabled = false;

        @DecimalMin("2.0") @DecimalMax("50.0")
        private BigDecimal mileageDropModeratePct = new BigDecimal("10.00");

        @DecimalMin("5.0") @DecimalMax("80.0")
        private BigDecimal mileageDropSignificantPct = new BigDecimal("20.00");

        @DecimalMin("0.1") @DecimalMax("20.0")
        private BigDecimal reserveFuelDefault = new BigDecimal("1.50");

        public boolean isAnimationEnabled() { return animationEnabled; }
        public void setAnimationEnabled(boolean animationEnabled) { this.animationEnabled = animationEnabled; }
        public boolean isNeonEnabled() { return neonEnabled; }
        public void setNeonEnabled(boolean neonEnabled) { this.neonEnabled = neonEnabled; }
        public String getAccentColor() { return accentColor; }
        public void setAccentColor(String accentColor) { this.accentColor = accentColor; }
        public String getDateFormat() { return dateFormat; }
        public void setDateFormat(String dateFormat) { this.dateFormat = dateFormat; }
        public Long getDefaultVehicleId() { return defaultVehicleId; }
        public void setDefaultVehicleId(Long defaultVehicleId) { this.defaultVehicleId = defaultVehicleId; }
        public boolean isNotificationEnabled() { return notificationEnabled; }
        public void setNotificationEnabled(boolean notificationEnabled) { this.notificationEnabled = notificationEnabled; }
        public boolean isBrowserNotificationsEnabled() { return browserNotificationsEnabled; }
        public void setBrowserNotificationsEnabled(boolean browserNotificationsEnabled) { this.browserNotificationsEnabled = browserNotificationsEnabled; }
        public BigDecimal getMileageDropModeratePct() { return mileageDropModeratePct; }
        public void setMileageDropModeratePct(BigDecimal mileageDropModeratePct) { this.mileageDropModeratePct = mileageDropModeratePct; }
        public BigDecimal getMileageDropSignificantPct() { return mileageDropSignificantPct; }
        public void setMileageDropSignificantPct(BigDecimal mileageDropSignificantPct) { this.mileageDropSignificantPct = mileageDropSignificantPct; }
        public BigDecimal getReserveFuelDefault() { return reserveFuelDefault; }
        public void setReserveFuelDefault(BigDecimal reserveFuelDefault) { this.reserveFuelDefault = reserveFuelDefault; }
    }
}

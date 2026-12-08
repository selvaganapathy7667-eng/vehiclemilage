package com.rideiq.model;

import java.math.BigDecimal;
import java.time.Instant;

public class UserPreference {
    private Long preferenceId;
    private Long userId;
    private boolean animationEnabled = true;
    private boolean neonEnabled = true;
    private String accentColor = "BLUE";
    private String dateFormat = "dd-MM-yyyy";
    private Long defaultVehicleId;
    private boolean notificationEnabled = true;
    private boolean browserNotificationsEnabled = false;
    private BigDecimal mileageDropModeratePct = new BigDecimal("10.00");
    private BigDecimal mileageDropSignificantPct = new BigDecimal("20.00");
    private BigDecimal reserveFuelDefault = new BigDecimal("1.50");
    private Instant createdAt;
    private Instant updatedAt;

    public Long getPreferenceId() { return preferenceId; }
    public void setPreferenceId(Long preferenceId) { this.preferenceId = preferenceId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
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
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}

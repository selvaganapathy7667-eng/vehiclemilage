package com.rideiq.model;

import java.math.BigDecimal;
import java.time.Instant;

public class MaintenanceSchedule {
    private Long scheduleId;
    private Long vehicleId;
    private Long userId;
    private String maintenanceType;
    private Integer intervalDays;
    private BigDecimal intervalKm;
    private Integer reminderDaysBefore;
    private BigDecimal reminderKmBefore;
    private boolean enabled;
    private Instant createdAt;
    private Instant updatedAt;

    public Long getScheduleId() { return scheduleId; }
    public void setScheduleId(Long scheduleId) { this.scheduleId = scheduleId; }
    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getMaintenanceType() { return maintenanceType; }
    public void setMaintenanceType(String maintenanceType) { this.maintenanceType = maintenanceType; }
    public Integer getIntervalDays() { return intervalDays; }
    public void setIntervalDays(Integer intervalDays) { this.intervalDays = intervalDays; }
    public BigDecimal getIntervalKm() { return intervalKm; }
    public void setIntervalKm(BigDecimal intervalKm) { this.intervalKm = intervalKm; }
    public Integer getReminderDaysBefore() { return reminderDaysBefore; }
    public void setReminderDaysBefore(Integer reminderDaysBefore) { this.reminderDaysBefore = reminderDaysBefore; }
    public BigDecimal getReminderKmBefore() { return reminderKmBefore; }
    public void setReminderKmBefore(BigDecimal reminderKmBefore) { this.reminderKmBefore = reminderKmBefore; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}

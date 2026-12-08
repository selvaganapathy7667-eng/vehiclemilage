package com.rideiq.model;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Registered ESP32 IoT hardware device paired to a user's vehicle.
 */
public class IotDevice {
    private Long id;
    private String deviceId;
    private Long userId;
    private Long vehicleId;
    private String deviceName;
    private String deviceSecretHash;
    private BigDecimal wheelCircumferenceM;
    private BigDecimal flowCalibrationFactor;
    private boolean active;
    private Instant lastSeenAt;
    private Integer lastRssi;
    private Instant createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
    public String getDeviceName() { return deviceName; }
    public void setDeviceName(String deviceName) { this.deviceName = deviceName; }
    public String getDeviceSecretHash() { return deviceSecretHash; }
    public void setDeviceSecretHash(String deviceSecretHash) { this.deviceSecretHash = deviceSecretHash; }
    public BigDecimal getWheelCircumferenceM() { return wheelCircumferenceM; }
    public void setWheelCircumferenceM(BigDecimal wheelCircumferenceM) { this.wheelCircumferenceM = wheelCircumferenceM; }
    public BigDecimal getFlowCalibrationFactor() { return flowCalibrationFactor; }
    public void setFlowCalibrationFactor(BigDecimal flowCalibrationFactor) { this.flowCalibrationFactor = flowCalibrationFactor; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Instant getLastSeenAt() { return lastSeenAt; }
    public void setLastSeenAt(Instant lastSeenAt) { this.lastSeenAt = lastSeenAt; }
    public Integer getLastRssi() { return lastRssi; }
    public void setLastRssi(Integer lastRssi) { this.lastRssi = lastRssi; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}

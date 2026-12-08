package com.rideiq.model;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Core IoTReading entity representing ESP32 sensor telemetry stored in IoTReading[].
 */
public class IoTReading {
    private Long id;
    private String deviceId;
    private String readingId;
    private Long vehicleId;
    private Long userId;
    private long wheelRotations;
    private BigDecimal distanceKm;
    private BigDecimal fuelConsumedLitres;
    private BigDecimal speedKmph;
    private BigDecimal fuelLevelPercent;
    private BigDecimal flowRateLph;
    private BigDecimal calculatedMileageKmpl;
    private String source = "IOT"; // IOT or SIMULATED
    private boolean simulated;
    private Instant readingTimestamp;
    private Instant receivedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }
    public String getReadingId() { return readingId; }
    public void setReadingId(String readingId) { this.readingId = readingId; }
    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public long getWheelRotations() { return wheelRotations; }
    public void setWheelRotations(long wheelRotations) { this.wheelRotations = wheelRotations; }
    public BigDecimal getDistanceKm() { return distanceKm; }
    public void setDistanceKm(BigDecimal distanceKm) { this.distanceKm = distanceKm; }
    public BigDecimal getFuelConsumedLitres() { return fuelConsumedLitres; }
    public void setFuelConsumedLitres(BigDecimal fuelConsumedLitres) { this.fuelConsumedLitres = fuelConsumedLitres; }
    public BigDecimal getSpeedKmph() { return speedKmph; }
    public void setSpeedKmph(BigDecimal speedKmph) { this.speedKmph = speedKmph; }
    public BigDecimal getFuelLevelPercent() { return fuelLevelPercent; }
    public void setFuelLevelPercent(BigDecimal fuelLevelPercent) { this.fuelLevelPercent = fuelLevelPercent; }
    public BigDecimal getFlowRateLph() { return flowRateLph; }
    public void setFlowRateLph(BigDecimal flowRateLph) { this.flowRateLph = flowRateLph; }
    public BigDecimal getCalculatedMileageKmpl() { return calculatedMileageKmpl; }
    public void setCalculatedMileageKmpl(BigDecimal calculatedMileageKmpl) { this.calculatedMileageKmpl = calculatedMileageKmpl; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public boolean isSimulated() { return simulated; }
    public void setSimulated(boolean simulated) { this.simulated = simulated; }
    public Instant getReadingTimestamp() { return readingTimestamp; }
    public void setReadingTimestamp(Instant readingTimestamp) { this.readingTimestamp = readingTimestamp; }
    public Instant getReceivedAt() { return receivedAt; }
    public void setReceivedAt(Instant receivedAt) { this.receivedAt = receivedAt; }
}

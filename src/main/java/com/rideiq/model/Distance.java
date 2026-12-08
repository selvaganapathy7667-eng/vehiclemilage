package com.rideiq.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

/**
 * Core Distance entity supporting manual odometer intervals and IoT Hall-effect wheel rotation measurements.
 * Formula: Distance (km) = Wheel rotations * Wheel circumference (m) / 1000.
 */
public class Distance {
    private Long distanceId;
    private Long vehicleId;
    private Long userId;
    private BigDecimal startOdometer;
    private BigDecimal endOdometer;
    private Long wheelRotations;
    private BigDecimal wheelCircumferenceM;
    private BigDecimal distanceTravelledKm;
    private Instant recordedAt;
    private String inputSource = "MANUAL"; // MANUAL, IOT, SIMULATED

    public static BigDecimal computeFromWheelRotations(long rotations, BigDecimal circumferenceMeters) {
        if (rotations < 0 || circumferenceMeters == null || circumferenceMeters.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Wheel rotations must be non-negative and circumference must be positive.");
        }
        return BigDecimal.valueOf(rotations)
                .multiply(circumferenceMeters)
                .divide(BigDecimal.valueOf(1000), 4, RoundingMode.HALF_UP);
    }

    public Long getDistanceId() { return distanceId; }
    public void setDistanceId(Long distanceId) { this.distanceId = distanceId; }
    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public BigDecimal getStartOdometer() { return startOdometer; }
    public void setStartOdometer(BigDecimal startOdometer) { this.startOdometer = startOdometer; }
    public BigDecimal getEndOdometer() { return endOdometer; }
    public void setEndOdometer(BigDecimal endOdometer) { this.endOdometer = endOdometer; }
    public Long getWheelRotations() { return wheelRotations; }
    public void setWheelRotations(Long wheelRotations) { this.wheelRotations = wheelRotations; }
    public BigDecimal getWheelCircumferenceM() { return wheelCircumferenceM; }
    public void setWheelCircumferenceM(BigDecimal wheelCircumferenceM) { this.wheelCircumferenceM = wheelCircumferenceM; }
    public BigDecimal getDistanceTravelledKm() { return distanceTravelledKm; }
    public void setDistanceTravelledKm(BigDecimal distanceTravelledKm) { this.distanceTravelledKm = distanceTravelledKm; }
    public Instant getRecordedAt() { return recordedAt; }
    public void setRecordedAt(Instant recordedAt) { this.recordedAt = recordedAt; }
    public String getInputSource() { return inputSource; }
    public void setInputSource(String inputSource) { this.inputSource = inputSource; }
}

package com.rideiq.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Core Mileage entity stored and processed in Mileage[] arrays.
 */
public class Mileage {
    private Long mileageId;
    private Long vehicleId;
    private Long userId;
    private LocalDate recordDate;
    private BigDecimal distanceKm;
    private BigDecimal fuelConsumed;
    private BigDecimal mileageValue;
    private String mileageUnit; // km/L or km/kg
    private BigDecimal costPerKm;
    private String source = "FULL_TANK_MANUAL"; // FULL_TANK_MANUAL, IOT_SENSOR, SIMULATED
    private String status = "MEASURED"; // BASELINE, PARTIAL_ACCUMULATING, MEASURED
    private Instant createdAt;

    public Long getMileageId() { return mileageId; }
    public void setMileageId(Long mileageId) { this.mileageId = mileageId; }
    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public LocalDate getRecordDate() { return recordDate; }
    public void setRecordDate(LocalDate recordDate) { this.recordDate = recordDate; }
    public BigDecimal getDistanceKm() { return distanceKm; }
    public void setDistanceKm(BigDecimal distanceKm) { this.distanceKm = distanceKm; }
    public BigDecimal getFuelConsumed() { return fuelConsumed; }
    public void setFuelConsumed(BigDecimal fuelConsumed) { this.fuelConsumed = fuelConsumed; }
    public BigDecimal getMileageValue() { return mileageValue; }
    public void setMileageValue(BigDecimal mileageValue) { this.mileageValue = mileageValue; }
    public String getMileageUnit() { return mileageUnit; }
    public void setMileageUnit(String mileageUnit) { this.mileageUnit = mileageUnit; }
    public BigDecimal getCostPerKm() { return costPerKm; }
    public void setCostPerKm(BigDecimal costPerKm) { this.costPerKm = costPerKm; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}

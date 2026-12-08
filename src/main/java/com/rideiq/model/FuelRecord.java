package com.rideiq.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public class FuelRecord {
    private Long recordId;
    private Long vehicleId;
    private Long userId;
    private LocalDate refillDate;
    private BigDecimal odometerReading;
    private BigDecimal fuelQuantity;
    private BigDecimal pricePerUnit;
    private BigDecimal totalCost;
    private boolean fullTank;
    private String fuelStation;
    private String stationLocation;
    private String notes;
    private Instant createdAt;
    private Instant updatedAt;

    public Long getRecordId() { return recordId; }
    public void setRecordId(Long recordId) { this.recordId = recordId; }
    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public LocalDate getRefillDate() { return refillDate; }
    public void setRefillDate(LocalDate refillDate) { this.refillDate = refillDate; }
    public BigDecimal getOdometerReading() { return odometerReading; }
    public void setOdometerReading(BigDecimal odometerReading) { this.odometerReading = odometerReading; }
    public BigDecimal getFuelQuantity() { return fuelQuantity; }
    public void setFuelQuantity(BigDecimal fuelQuantity) { this.fuelQuantity = fuelQuantity; }
    public BigDecimal getPricePerUnit() { return pricePerUnit; }
    public void setPricePerUnit(BigDecimal pricePerUnit) { this.pricePerUnit = pricePerUnit; }
    public BigDecimal getTotalCost() { return totalCost; }
    public void setTotalCost(BigDecimal totalCost) { this.totalCost = totalCost; }
    public boolean isFullTank() { return fullTank; }
    public void setFullTank(boolean fullTank) { this.fullTank = fullTank; }
    public String getFuelStation() { return fuelStation; }
    public void setFuelStation(String fuelStation) { this.fuelStation = fuelStation; }
    public String getStationLocation() { return stationLocation; }
    public void setStationLocation(String stationLocation) { this.stationLocation = stationLocation; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}

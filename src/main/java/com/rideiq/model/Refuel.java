package com.rideiq.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Core Refuel entity for array-based fuel management (manual and IoT-assisted entries).
 */
public class Refuel {
    private Long refuelId;
    private Long vehicleId;
    private Long userId;
    private LocalDate refillDate;
    private BigDecimal fuelQuantity;
    private BigDecimal pricePerUnit;
    private BigDecimal totalCost;
    private BigDecimal odometerReading;
    private boolean fullTank;
    private String fuelStation;
    private String stationLocation;
    private String notes;
    private String inputSource = "MANUAL"; // MANUAL, IOT_ASSISTED, SIMULATED
    private Instant createdAt;
    private Instant updatedAt;

    public static Refuel fromFuelRecord(FuelRecord f) {
        Refuel r = new Refuel();
        r.setRefuelId(f.getRecordId());
        r.setVehicleId(f.getVehicleId());
        r.setUserId(f.getUserId());
        r.setRefillDate(f.getRefillDate());
        r.setFuelQuantity(f.getFuelQuantity());
        r.setPricePerUnit(f.getPricePerUnit());
        r.setTotalCost(f.getTotalCost());
        r.setOdometerReading(f.getOdometerReading());
        r.setFullTank(f.isFullTank());
        r.setFuelStation(f.getFuelStation());
        r.setStationLocation(f.getStationLocation());
        r.setNotes(f.getNotes());
        r.setInputSource("MANUAL");
        r.setCreatedAt(f.getCreatedAt());
        r.setUpdatedAt(f.getUpdatedAt());
        return r;
    }

    public FuelRecord toFuelRecord() {
        FuelRecord f = new FuelRecord();
        f.setRecordId(this.refuelId);
        f.setVehicleId(this.vehicleId);
        f.setUserId(this.userId);
        f.setRefillDate(this.refillDate);
        f.setFuelQuantity(this.fuelQuantity);
        f.setPricePerUnit(this.pricePerUnit);
        f.setTotalCost(this.totalCost);
        f.setOdometerReading(this.odometerReading);
        f.setFullTank(this.fullTank);
        f.setFuelStation(this.fuelStation);
        f.setStationLocation(this.stationLocation);
        f.setNotes(this.notes);
        f.setCreatedAt(this.createdAt);
        f.setUpdatedAt(this.updatedAt);
        return f;
    }

    public Long getRefuelId() { return refuelId; }
    public void setRefuelId(Long refuelId) { this.refuelId = refuelId; }
    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public LocalDate getRefillDate() { return refillDate; }
    public void setRefillDate(LocalDate refillDate) { this.refillDate = refillDate; }
    public BigDecimal getFuelQuantity() { return fuelQuantity; }
    public void setFuelQuantity(BigDecimal fuelQuantity) { this.fuelQuantity = fuelQuantity; }
    public BigDecimal getPricePerUnit() { return pricePerUnit; }
    public void setPricePerUnit(BigDecimal pricePerUnit) { this.pricePerUnit = pricePerUnit; }
    public BigDecimal getTotalCost() { return totalCost; }
    public void setTotalCost(BigDecimal totalCost) { this.totalCost = totalCost; }
    public BigDecimal getOdometerReading() { return odometerReading; }
    public void setOdometerReading(BigDecimal odometerReading) { this.odometerReading = odometerReading; }
    public boolean isFullTank() { return fullTank; }
    public void setFullTank(boolean fullTank) { this.fullTank = fullTank; }
    public String getFuelStation() { return fuelStation; }
    public void setFuelStation(String fuelStation) { this.fuelStation = fuelStation; }
    public String getStationLocation() { return stationLocation; }
    public void setStationLocation(String stationLocation) { this.stationLocation = stationLocation; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getInputSource() { return inputSource; }
    public void setInputSource(String inputSource) { this.inputSource = inputSource; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}

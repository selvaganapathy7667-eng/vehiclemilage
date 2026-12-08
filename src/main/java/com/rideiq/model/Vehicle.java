package com.rideiq.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public class Vehicle {
    private Long vehicleId;
    private Long userId;
    private String vehicleName;
    private String brand;
    private String model;
    private String registrationNumber;
    private String vehicleType;
    private String fuelType;
    private Integer manufacturingYear;
    private LocalDate purchaseDate;
    private BigDecimal initialOdometer;
    private BigDecimal tankCapacity;
    private BigDecimal targetMileage;
    private BigDecimal reserveFuelLevel;
    private String imagePath;
    private Instant createdAt;
    private Instant updatedAt;

    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getVehicleName() { return vehicleName; }
    public void setVehicleName(String vehicleName) { this.vehicleName = vehicleName; }
    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public String getRegistrationNumber() { return registrationNumber; }
    public void setRegistrationNumber(String registrationNumber) { this.registrationNumber = registrationNumber; }
    public String getVehicleType() { return vehicleType; }
    public void setVehicleType(String vehicleType) { this.vehicleType = vehicleType; }
    public String getFuelType() { return fuelType; }
    public void setFuelType(String fuelType) { this.fuelType = fuelType; }
    public Integer getManufacturingYear() { return manufacturingYear; }
    public void setManufacturingYear(Integer manufacturingYear) { this.manufacturingYear = manufacturingYear; }
    public LocalDate getPurchaseDate() { return purchaseDate; }
    public void setPurchaseDate(LocalDate purchaseDate) { this.purchaseDate = purchaseDate; }
    public BigDecimal getInitialOdometer() { return initialOdometer; }
    public void setInitialOdometer(BigDecimal initialOdometer) { this.initialOdometer = initialOdometer; }
    public BigDecimal getTankCapacity() { return tankCapacity; }
    public void setTankCapacity(BigDecimal tankCapacity) { this.tankCapacity = tankCapacity; }
    public BigDecimal getTargetMileage() { return targetMileage; }
    public void setTargetMileage(BigDecimal targetMileage) { this.targetMileage = targetMileage; }
    public BigDecimal getReserveFuelLevel() { return reserveFuelLevel; }
    public void setReserveFuelLevel(BigDecimal reserveFuelLevel) { this.reserveFuelLevel = reserveFuelLevel; }
    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}

package com.rideiq.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class VehicleDTOs {

    private VehicleDTOs() {}

    public static class VehicleRequest {
        @NotBlank(message = "Vehicle name is required.")
        @Size(max = 100)
        private String vehicleName;

        @NotBlank(message = "Brand is required.")
        @Size(max = 80)
        private String brand;

        @NotBlank(message = "Model is required.")
        @Size(max = 80)
        private String model;

        @NotBlank(message = "Registration number is required.")
        @Size(max = 40)
        private String registrationNumber;

        @NotBlank(message = "Vehicle type is required.")
        private String vehicleType; // MOTORCYCLE, SCOOTER, CAR, OTHER

        @NotBlank(message = "Fuel type is required.")
        private String fuelType; // PETROL, DIESEL, CNG

        @Min(1950) @Max(2035)
        private Integer manufacturingYear;

        private LocalDate purchaseDate;

        @NotNull(message = "Initial odometer reading is required.")
        @DecimalMin(value = "0.0", message = "Initial odometer cannot be negative.")
        private BigDecimal initialOdometer;

        @NotNull(message = "Tank capacity is required.")
        @DecimalMin(value = "1.0", message = "Tank capacity must be positive.")
        private BigDecimal tankCapacity;

        @NotNull(message = "Target mileage is required.")
        @DecimalMin(value = "1.0", message = "Target mileage must be positive.")
        private BigDecimal targetMileage;

        @DecimalMin(value = "0.0", message = "Reserve fuel level cannot be negative.")
        private BigDecimal reserveFuelLevel;

        @Size(max = 255)
        private String imagePath;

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
    }

    public static class VehicleCardResponse {
        private Long vehicleId;
        private String vehicleName;
        private String brand;
        private String model;
        private String registrationNumber;
        private String vehicleType;
        private String fuelType;
        private String fuelUnit;
        private String mileageUnit;
        private Integer manufacturingYear;
        private LocalDate purchaseDate;
        private BigDecimal initialOdometer;
        private BigDecimal latestOdometer;
        private BigDecimal tankCapacity;
        private BigDecimal targetMileage;
        private BigDecimal reserveFuelLevel;
        private String imagePath;
        private BigDecimal latestMileage;
        private BigDecimal averageMileage;
        private BigDecimal totalFuelExpenses;
        private BigDecimal totalFuelConsumed;
        private BigDecimal totalDistanceTravelled;
        private BigDecimal estimatedRangeKm;
        private String maintenanceStatus;
        private Integer efficiencyScore;
        private String efficiencyClassification;
        private int refillCount;

        public Long getVehicleId() { return vehicleId; }
        public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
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
        public String getFuelUnit() { return fuelUnit; }
        public void setFuelUnit(String fuelUnit) { this.fuelUnit = fuelUnit; }
        public String getMileageUnit() { return mileageUnit; }
        public void setMileageUnit(String mileageUnit) { this.mileageUnit = mileageUnit; }
        public Integer getManufacturingYear() { return manufacturingYear; }
        public void setManufacturingYear(Integer manufacturingYear) { this.manufacturingYear = manufacturingYear; }
        public LocalDate getPurchaseDate() { return purchaseDate; }
        public void setPurchaseDate(LocalDate purchaseDate) { this.purchaseDate = purchaseDate; }
        public BigDecimal getInitialOdometer() { return initialOdometer; }
        public void setInitialOdometer(BigDecimal initialOdometer) { this.initialOdometer = initialOdometer; }
        public BigDecimal getLatestOdometer() { return latestOdometer; }
        public void setLatestOdometer(BigDecimal latestOdometer) { this.latestOdometer = latestOdometer; }
        public BigDecimal getTankCapacity() { return tankCapacity; }
        public void setTankCapacity(BigDecimal tankCapacity) { this.tankCapacity = tankCapacity; }
        public BigDecimal getTargetMileage() { return targetMileage; }
        public void setTargetMileage(BigDecimal targetMileage) { this.targetMileage = targetMileage; }
        public BigDecimal getReserveFuelLevel() { return reserveFuelLevel; }
        public void setReserveFuelLevel(BigDecimal reserveFuelLevel) { this.reserveFuelLevel = reserveFuelLevel; }
        public String getImagePath() { return imagePath; }
        public void setImagePath(String imagePath) { this.imagePath = imagePath; }
        public BigDecimal getLatestMileage() { return latestMileage; }
        public void setLatestMileage(BigDecimal latestMileage) { this.latestMileage = latestMileage; }
        public BigDecimal getAverageMileage() { return averageMileage; }
        public void setAverageMileage(BigDecimal averageMileage) { this.averageMileage = averageMileage; }
        public BigDecimal getTotalFuelExpenses() { return totalFuelExpenses; }
        public void setTotalFuelExpenses(BigDecimal totalFuelExpenses) { this.totalFuelExpenses = totalFuelExpenses; }
        public BigDecimal getTotalFuelConsumed() { return totalFuelConsumed; }
        public void setTotalFuelConsumed(BigDecimal totalFuelConsumed) { this.totalFuelConsumed = totalFuelConsumed; }
        public BigDecimal getTotalDistanceTravelled() { return totalDistanceTravelled; }
        public void setTotalDistanceTravelled(BigDecimal totalDistanceTravelled) { this.totalDistanceTravelled = totalDistanceTravelled; }
        public BigDecimal getEstimatedRangeKm() { return estimatedRangeKm; }
        public void setEstimatedRangeKm(BigDecimal estimatedRangeKm) { this.estimatedRangeKm = estimatedRangeKm; }
        public String getMaintenanceStatus() { return maintenanceStatus; }
        public void setMaintenanceStatus(String maintenanceStatus) { this.maintenanceStatus = maintenanceStatus; }
        public Integer getEfficiencyScore() { return efficiencyScore; }
        public void setEfficiencyScore(Integer efficiencyScore) { this.efficiencyScore = efficiencyScore; }
        public String getEfficiencyClassification() { return efficiencyClassification; }
        public void setEfficiencyClassification(String efficiencyClassification) { this.efficiencyClassification = efficiencyClassification; }
        public int getRefillCount() { return refillCount; }
        public void setRefillCount(int refillCount) { this.refillCount = refillCount; }
    }
}

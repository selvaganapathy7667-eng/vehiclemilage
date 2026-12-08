package com.rideiq.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class ToolsDTOs {

    private ToolsDTOs() {}

    public static class TripCalculationRequest {
        @NotNull(message = "Vehicle is required.")
        private Long vehicleId;

        @Size(max = 120)
        private String tripName;

        @NotNull(message = "Trip distance is required.")
        @DecimalMin(value = "0.1", message = "Distance must be positive.")
        private BigDecimal distance;

        private boolean roundTrip = false;

        @DecimalMin(value = "0.1", message = "Mileage must be positive.")
        private BigDecimal overrideMileage;

        @NotNull(message = "Fuel price is required.")
        @DecimalMin(value = "1.0", message = "Fuel price must be positive.")
        private BigDecimal fuelPrice;

        @Min(1) @Max(50)
        private int passengerCount = 1;

        @DecimalMin("0.0")
        private BigDecimal tollCost = BigDecimal.ZERO;

        @DecimalMin("0.0")
        private BigDecimal parkingCost = BigDecimal.ZERO;

        private boolean saveEstimate = false;

        public Long getVehicleId() { return vehicleId; }
        public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
        public String getTripName() { return tripName; }
        public void setTripName(String tripName) { this.tripName = tripName; }
        public BigDecimal getDistance() { return distance; }
        public void setDistance(BigDecimal distance) { this.distance = distance; }
        public boolean isRoundTrip() { return roundTrip; }
        public void setRoundTrip(boolean roundTrip) { this.roundTrip = roundTrip; }
        public BigDecimal getOverrideMileage() { return overrideMileage; }
        public void setOverrideMileage(BigDecimal overrideMileage) { this.overrideMileage = overrideMileage; }
        public BigDecimal getFuelPrice() { return fuelPrice; }
        public void setFuelPrice(BigDecimal fuelPrice) { this.fuelPrice = fuelPrice; }
        public int getPassengerCount() { return passengerCount; }
        public void setPassengerCount(int passengerCount) { this.passengerCount = passengerCount; }
        public BigDecimal getTollCost() { return tollCost; }
        public void setTollCost(BigDecimal tollCost) { this.tollCost = tollCost; }
        public BigDecimal getParkingCost() { return parkingCost; }
        public void setParkingCost(BigDecimal parkingCost) { this.parkingCost = parkingCost; }
        public boolean isSaveEstimate() { return saveEstimate; }
        public void setSaveEstimate(boolean saveEstimate) { this.saveEstimate = saveEstimate; }
    }

    public static class TripCalculationResponse {
        private Long tripId;
        private Long vehicleId;
        private String vehicleName;
        private String fuelUnit;
        private String mileageUnit;
        private String tripName;
        private BigDecimal distance;
        private boolean roundTrip;
        private BigDecimal totalDistance;
        private BigDecimal mileageUsed;
        private String mileageSource; // HISTORICAL_AVERAGE, TARGET_MILEAGE, MANUAL_OVERRIDE
        private BigDecimal fuelPrice;
        private BigDecimal fuelRequired;
        private BigDecimal fuelCost;
        private BigDecimal tollCost;
        private BigDecimal parkingCost;
        private BigDecimal totalTripCost;
        private int passengerCount;
        private BigDecimal costPerPerson;
        private List<VehicleComparisonItem> vehicleComparisons;
        private String createdAt;

        public Long getTripId() { return tripId; }
        public void setTripId(Long tripId) { this.tripId = tripId; }
        public Long getVehicleId() { return vehicleId; }
        public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
        public String getVehicleName() { return vehicleName; }
        public void setVehicleName(String vehicleName) { this.vehicleName = vehicleName; }
        public String getFuelUnit() { return fuelUnit; }
        public void setFuelUnit(String fuelUnit) { this.fuelUnit = fuelUnit; }
        public String getMileageUnit() { return mileageUnit; }
        public void setMileageUnit(String mileageUnit) { this.mileageUnit = mileageUnit; }
        public String getTripName() { return tripName; }
        public void setTripName(String tripName) { this.tripName = tripName; }
        public BigDecimal getDistance() { return distance; }
        public void setDistance(BigDecimal distance) { this.distance = distance; }
        public boolean isRoundTrip() { return roundTrip; }
        public void setRoundTrip(boolean roundTrip) { this.roundTrip = roundTrip; }
        public BigDecimal getTotalDistance() { return totalDistance; }
        public void setTotalDistance(BigDecimal totalDistance) { this.totalDistance = totalDistance; }
        public BigDecimal getMileageUsed() { return mileageUsed; }
        public void setMileageUsed(BigDecimal mileageUsed) { this.mileageUsed = mileageUsed; }
        public String getMileageSource() { return mileageSource; }
        public void setMileageSource(String mileageSource) { this.mileageSource = mileageSource; }
        public BigDecimal getFuelPrice() { return fuelPrice; }
        public void setFuelPrice(BigDecimal fuelPrice) { this.fuelPrice = fuelPrice; }
        public BigDecimal getFuelRequired() { return fuelRequired; }
        public void setFuelRequired(BigDecimal fuelRequired) { this.fuelRequired = fuelRequired; }
        public BigDecimal getFuelCost() { return fuelCost; }
        public void setFuelCost(BigDecimal fuelCost) { this.fuelCost = fuelCost; }
        public BigDecimal getTollCost() { return tollCost; }
        public void setTollCost(BigDecimal tollCost) { this.tollCost = tollCost; }
        public BigDecimal getParkingCost() { return parkingCost; }
        public void setParkingCost(BigDecimal parkingCost) { this.parkingCost = parkingCost; }
        public BigDecimal getTotalTripCost() { return totalTripCost; }
        public void setTotalTripCost(BigDecimal totalTripCost) { this.totalTripCost = totalTripCost; }
        public int getPassengerCount() { return passengerCount; }
        public void setPassengerCount(int passengerCount) { this.passengerCount = passengerCount; }
        public BigDecimal getCostPerPerson() { return costPerPerson; }
        public void setCostPerPerson(BigDecimal costPerPerson) { this.costPerPerson = costPerPerson; }
        public List<VehicleComparisonItem> getVehicleComparisons() { return vehicleComparisons; }
        public void setVehicleComparisons(List<VehicleComparisonItem> vehicleComparisons) { this.vehicleComparisons = vehicleComparisons; }
        public String getCreatedAt() { return createdAt; }
        public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    }

    public static class VehicleComparisonItem {
        private Long vehicleId;
        private String vehicleName;
        private String fuelType;
        private BigDecimal mileageUsed;
        private BigDecimal fuelRequired;
        private BigDecimal totalTripCost;

        public Long getVehicleId() { return vehicleId; }
        public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
        public String getVehicleName() { return vehicleName; }
        public void setVehicleName(String vehicleName) { this.vehicleName = vehicleName; }
        public String getFuelType() { return fuelType; }
        public void setFuelType(String fuelType) { this.fuelType = fuelType; }
        public BigDecimal getMileageUsed() { return mileageUsed; }
        public void setMileageUsed(BigDecimal mileageUsed) { this.mileageUsed = mileageUsed; }
        public BigDecimal getFuelRequired() { return fuelRequired; }
        public void setFuelRequired(BigDecimal fuelRequired) { this.fuelRequired = fuelRequired; }
        public BigDecimal getTotalTripCost() { return totalTripCost; }
        public void setTotalTripCost(BigDecimal totalTripCost) { this.totalTripCost = totalTripCost; }
    }

    public static class FuelRangeRequest {
        @NotNull(message = "Vehicle is required.")
        private Long vehicleId;

        @NotNull(message = "Estimated remaining fuel is required.")
        @DecimalMin("0.0")
        private BigDecimal remainingFuel;

        @DecimalMin("0.1")
        private BigDecimal overrideMileage;

        @DecimalMin("0.0")
        private BigDecimal reserveFuel;

        public Long getVehicleId() { return vehicleId; }
        public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
        public BigDecimal getRemainingFuel() { return remainingFuel; }
        public void setRemainingFuel(BigDecimal remainingFuel) { this.remainingFuel = remainingFuel; }
        public BigDecimal getOverrideMileage() { return overrideMileage; }
        public void setOverrideMileage(BigDecimal overrideMileage) { this.overrideMileage = overrideMileage; }
        public BigDecimal getReserveFuel() { return reserveFuel; }
        public void setReserveFuel(BigDecimal reserveFuel) { this.reserveFuel = reserveFuel; }
    }

    public static class FuelRangeResponse {
        private Long vehicleId;
        private String vehicleName;
        private String fuelUnit;
        private String mileageUnit;
        private BigDecimal tankCapacity;
        private BigDecimal remainingFuel;
        private BigDecimal reserveFuel;
        private BigDecimal usableFuelAfterReserve;
        private BigDecimal mileageUsed;
        private String mileageSource;
        private BigDecimal estimatedTotalRangeKm;
        private BigDecimal estimatedUsableRangeKm;
        private BigDecimal fuelPercentage;
        private boolean lowFuelWarning;
        private String disclaimer;

        public Long getVehicleId() { return vehicleId; }
        public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
        public String getVehicleName() { return vehicleName; }
        public void setVehicleName(String vehicleName) { this.vehicleName = vehicleName; }
        public String getFuelUnit() { return fuelUnit; }
        public void setFuelUnit(String fuelUnit) { this.fuelUnit = fuelUnit; }
        public String getMileageUnit() { return mileageUnit; }
        public void setMileageUnit(String mileageUnit) { this.mileageUnit = mileageUnit; }
        public BigDecimal getTankCapacity() { return tankCapacity; }
        public void setTankCapacity(BigDecimal tankCapacity) { this.tankCapacity = tankCapacity; }
        public BigDecimal getRemainingFuel() { return remainingFuel; }
        public void setRemainingFuel(BigDecimal remainingFuel) { this.remainingFuel = remainingFuel; }
        public BigDecimal getReserveFuel() { return reserveFuel; }
        public void setReserveFuel(BigDecimal reserveFuel) { this.reserveFuel = reserveFuel; }
        public BigDecimal getUsableFuelAfterReserve() { return usableFuelAfterReserve; }
        public void setUsableFuelAfterReserve(BigDecimal usableFuelAfterReserve) { this.usableFuelAfterReserve = usableFuelAfterReserve; }
        public BigDecimal getMileageUsed() { return mileageUsed; }
        public void setMileageUsed(BigDecimal mileageUsed) { this.mileageUsed = mileageUsed; }
        public String getMileageSource() { return mileageSource; }
        public void setMileageSource(String mileageSource) { this.mileageSource = mileageSource; }
        public BigDecimal getEstimatedTotalRangeKm() { return estimatedTotalRangeKm; }
        public void setEstimatedTotalRangeKm(BigDecimal estimatedTotalRangeKm) { this.estimatedTotalRangeKm = estimatedTotalRangeKm; }
        public BigDecimal getEstimatedUsableRangeKm() { return estimatedUsableRangeKm; }
        public void setEstimatedUsableRangeKm(BigDecimal estimatedUsableRangeKm) { this.estimatedUsableRangeKm = estimatedUsableRangeKm; }
        public BigDecimal getFuelPercentage() { return fuelPercentage; }
        public void setFuelPercentage(BigDecimal fuelPercentage) { this.fuelPercentage = fuelPercentage; }
        public boolean isLowFuelWarning() { return lowFuelWarning; }
        public void setLowFuelWarning(boolean lowFuelWarning) { this.lowFuelWarning = lowFuelWarning; }
        public String getDisclaimer() { return disclaimer; }
        public void setDisclaimer(String disclaimer) { this.disclaimer = disclaimer; }
    }

    public static class MaintenanceRequest {
        @NotNull(message = "Vehicle is required.")
        private Long vehicleId;

        @NotBlank(message = "Maintenance category is required.")
        @Size(max = 60)
        private String maintenanceType;

        @NotNull(message = "Service date is required.")
        private LocalDate serviceDate;

        @DecimalMin("0.0")
        private BigDecimal serviceOdometer;

        private LocalDate nextServiceDate;

        @DecimalMin("0.0")
        private BigDecimal nextServiceOdometer;

        @DecimalMin("0.0")
        private BigDecimal maintenanceCost = BigDecimal.ZERO;

        @Size(max = 120)
        private String serviceCentre;

        private String status = "UPCOMING";

        @Size(max = 500)
        private String notes;

        public Long getVehicleId() { return vehicleId; }
        public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
        public String getMaintenanceType() { return maintenanceType; }
        public void setMaintenanceType(String maintenanceType) { this.maintenanceType = maintenanceType; }
        public LocalDate getServiceDate() { return serviceDate; }
        public void setServiceDate(LocalDate serviceDate) { this.serviceDate = serviceDate; }
        public BigDecimal getServiceOdometer() { return serviceOdometer; }
        public void setServiceOdometer(BigDecimal serviceOdometer) { this.serviceOdometer = serviceOdometer; }
        public LocalDate getNextServiceDate() { return nextServiceDate; }
        public void setNextServiceDate(LocalDate nextServiceDate) { this.nextServiceDate = nextServiceDate; }
        public BigDecimal getNextServiceOdometer() { return nextServiceOdometer; }
        public void setNextServiceOdometer(BigDecimal nextServiceOdometer) { this.nextServiceOdometer = nextServiceOdometer; }
        public BigDecimal getMaintenanceCost() { return maintenanceCost; }
        public void setMaintenanceCost(BigDecimal maintenanceCost) { this.maintenanceCost = maintenanceCost; }
        public String getServiceCentre() { return serviceCentre; }
        public void setServiceCentre(String serviceCentre) { this.serviceCentre = serviceCentre; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }

    public static class MaintenanceScheduleRequest {
        @NotNull
        private Long vehicleId;
        @NotBlank
        private String maintenanceType;
        @Min(1)
        private Integer intervalDays;
        @DecimalMin("10.0")
        private BigDecimal intervalKm;
        @Min(1)
        private Integer reminderDaysBefore = 7;
        @DecimalMin("10.0")
        private BigDecimal reminderKmBefore = new BigDecimal("300.00");
        private boolean enabled = true;

        public Long getVehicleId() { return vehicleId; }
        public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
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
    }

    public static class BudgetRequest {
        private Long vehicleId; // null for overall monthly budget

        @Min(1) @Max(12)
        private int budgetMonth;

        @Min(2000) @Max(2100)
        private int budgetYear;

        @NotNull
        @DecimalMin(value = "1.0", message = "Budget amount must be greater than zero.")
        private BigDecimal budgetAmount;

        public Long getVehicleId() { return vehicleId; }
        public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
        public int getBudgetMonth() { return budgetMonth; }
        public void setBudgetMonth(int budgetMonth) { this.budgetMonth = budgetMonth; }
        public int getBudgetYear() { return budgetYear; }
        public void setBudgetYear(int budgetYear) { this.budgetYear = budgetYear; }
        public BigDecimal getBudgetAmount() { return budgetAmount; }
        public void setBudgetAmount(BigDecimal budgetAmount) { this.budgetAmount = budgetAmount; }
    }
}

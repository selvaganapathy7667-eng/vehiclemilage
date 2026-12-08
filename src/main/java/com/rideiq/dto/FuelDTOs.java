package com.rideiq.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class FuelDTOs {

    private FuelDTOs() {}

    public static class FuelRecordRequest {
        @NotNull(message = "Vehicle is required.")
        private Long vehicleId;

        @NotNull(message = "Refill date is required.")
        private LocalDate refillDate;

        @NotNull(message = "Odometer reading is required.")
        @DecimalMin(value = "0.0", message = "Odometer reading cannot be negative.")
        private BigDecimal odometerReading;

        @NotNull(message = "Fuel quantity is required.")
        @DecimalMin(value = "0.01", message = "Fuel quantity must be greater than zero.")
        private BigDecimal fuelQuantity;

        @NotNull(message = "Price per unit is required.")
        @DecimalMin(value = "0.01", message = "Price per unit must be greater than zero.")
        private BigDecimal pricePerUnit;

        private BigDecimal totalCost;

        private boolean fullTank = true;

        @Size(max = 120)
        private String fuelStation;

        @Size(max = 120)
        private String stationLocation;

        @Size(max = 500)
        private String notes;

        private Long receiptId;

        public Long getVehicleId() { return vehicleId; }
        public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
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
        public Long getReceiptId() { return receiptId; }
        public void setReceiptId(Long receiptId) { this.receiptId = receiptId; }
    }

    public static class FuelRecordResponse {
        private Long recordId;
        private Long vehicleId;
        private String vehicleName;
        private String fuelType;
        private String fuelUnit;
        private String mileageUnit;
        private LocalDate refillDate;
        private BigDecimal odometerReading;
        private BigDecimal fuelQuantity;
        private BigDecimal pricePerUnit;
        private BigDecimal totalCost;
        private boolean fullTank;
        private String fuelStation;
        private String stationLocation;
        private String notes;
        private BigDecimal calculatedMileage;
        private BigDecimal intervalDistance;
        private BigDecimal costPerKm;
        private String intervalStatus; // BASELINE, MEASURED, PARTIAL_ACCUMULATING

        public Long getRecordId() { return recordId; }
        public void setRecordId(Long recordId) { this.recordId = recordId; }
        public Long getVehicleId() { return vehicleId; }
        public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
        public String getVehicleName() { return vehicleName; }
        public void setVehicleName(String vehicleName) { this.vehicleName = vehicleName; }
        public String getFuelType() { return fuelType; }
        public void setFuelType(String fuelType) { this.fuelType = fuelType; }
        public String getFuelUnit() { return fuelUnit; }
        public void setFuelUnit(String fuelUnit) { this.fuelUnit = fuelUnit; }
        public String getMileageUnit() { return mileageUnit; }
        public void setMileageUnit(String mileageUnit) { this.mileageUnit = mileageUnit; }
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
        public BigDecimal getCalculatedMileage() { return calculatedMileage; }
        public void setCalculatedMileage(BigDecimal calculatedMileage) { this.calculatedMileage = calculatedMileage; }
        public BigDecimal getIntervalDistance() { return intervalDistance; }
        public void setIntervalDistance(BigDecimal intervalDistance) { this.intervalDistance = intervalDistance; }
        public BigDecimal getCostPerKm() { return costPerKm; }
        public void setCostPerKm(BigDecimal costPerKm) { this.costPerKm = costPerKm; }
        public String getIntervalStatus() { return intervalStatus; }
        public void setIntervalStatus(String intervalStatus) { this.intervalStatus = intervalStatus; }
    }

    public static class PagedFuelResponse {
        private List<FuelRecordResponse> items;
        private int page;
        private int size;
        private long totalItems;
        private int totalPages;

        public List<FuelRecordResponse> getItems() { return items; }
        public void setItems(List<FuelRecordResponse> items) { this.items = items; }
        public int getPage() { return page; }
        public void setPage(int page) { this.page = page; }
        public int getSize() { return size; }
        public void setSize(int size) { this.size = size; }
        public long getTotalItems() { return totalItems; }
        public void setTotalItems(long totalItems) { this.totalItems = totalItems; }
        public int getTotalPages() { return totalPages; }
        public void setTotalPages(int totalPages) { this.totalPages = totalPages; }
    }
}

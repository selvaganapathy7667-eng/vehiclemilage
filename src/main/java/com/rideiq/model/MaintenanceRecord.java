package com.rideiq.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public class MaintenanceRecord {
    private Long maintenanceId;
    private Long vehicleId;
    private Long userId;
    private String maintenanceType;
    private LocalDate serviceDate;
    private BigDecimal serviceOdometer;
    private LocalDate nextServiceDate;
    private BigDecimal nextServiceOdometer;
    private BigDecimal maintenanceCost;
    private String serviceCentre;
    private String status;
    private String notes;
    private Instant completedAt;
    private Instant createdAt;
    private Instant updatedAt;

    public Long getMaintenanceId() { return maintenanceId; }
    public void setMaintenanceId(Long maintenanceId) { this.maintenanceId = maintenanceId; }
    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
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
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}

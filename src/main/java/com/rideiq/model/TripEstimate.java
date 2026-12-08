package com.rideiq.model;

import java.math.BigDecimal;
import java.time.Instant;

public class TripEstimate {
    private Long tripId;
    private Long userId;
    private Long vehicleId;
    private String tripName;
    private BigDecimal distance;
    private boolean roundTrip;
    private BigDecimal totalDistance;
    private BigDecimal estimatedMileage;
    private BigDecimal fuelPrice;
    private BigDecimal fuelRequired;
    private BigDecimal tollCost;
    private BigDecimal parkingCost;
    private BigDecimal estimatedCost;
    private int passengerCount;
    private BigDecimal costPerPerson;
    private Instant createdAt;

    public Long getTripId() { return tripId; }
    public void setTripId(Long tripId) { this.tripId = tripId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
    public String getTripName() { return tripName; }
    public void setTripName(String tripName) { this.tripName = tripName; }
    public BigDecimal getDistance() { return distance; }
    public void setDistance(BigDecimal distance) { this.distance = distance; }
    public boolean isRoundTrip() { return roundTrip; }
    public void setRoundTrip(boolean roundTrip) { this.roundTrip = roundTrip; }
    public BigDecimal getTotalDistance() { return totalDistance; }
    public void setTotalDistance(BigDecimal totalDistance) { this.totalDistance = totalDistance; }
    public BigDecimal getEstimatedMileage() { return estimatedMileage; }
    public void setEstimatedMileage(BigDecimal estimatedMileage) { this.estimatedMileage = estimatedMileage; }
    public BigDecimal getFuelPrice() { return fuelPrice; }
    public void setFuelPrice(BigDecimal fuelPrice) { this.fuelPrice = fuelPrice; }
    public BigDecimal getFuelRequired() { return fuelRequired; }
    public void setFuelRequired(BigDecimal fuelRequired) { this.fuelRequired = fuelRequired; }
    public BigDecimal getTollCost() { return tollCost; }
    public void setTollCost(BigDecimal tollCost) { this.tollCost = tollCost; }
    public BigDecimal getParkingCost() { return parkingCost; }
    public void setParkingCost(BigDecimal parkingCost) { this.parkingCost = parkingCost; }
    public BigDecimal getEstimatedCost() { return estimatedCost; }
    public void setEstimatedCost(BigDecimal estimatedCost) { this.estimatedCost = estimatedCost; }
    public int getPassengerCount() { return passengerCount; }
    public void setPassengerCount(int passengerCount) { this.passengerCount = passengerCount; }
    public BigDecimal getCostPerPerson() { return costPerPerson; }
    public void setCostPerPerson(BigDecimal costPerPerson) { this.costPerPerson = costPerPerson; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}

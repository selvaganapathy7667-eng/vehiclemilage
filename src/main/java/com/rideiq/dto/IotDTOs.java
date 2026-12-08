package com.rideiq.dto;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class IotDTOs {

    private IotDTOs() {}

    public static class RegisterDeviceRequest {
        @NotNull(message = "Vehicle is required.")
        private Long vehicleId;

        @Size(max = 80)
        private String deviceId;

        @NotBlank(message = "Device name is required.")
        @Size(max = 100)
        private String deviceName;

        @DecimalMin("0.5") @DecimalMax("4.0")
        private BigDecimal wheelCircumferenceM = new BigDecimal("1.850");

        @DecimalMin("10.0") @DecimalMax("2000.0")
        private BigDecimal flowCalibrationFactor = new BigDecimal("450.000");

        public Long getVehicleId() { return vehicleId; }
        public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
        public String getDeviceId() { return deviceId; }
        public void setDeviceId(String deviceId) { this.deviceId = deviceId; }
        public String getDeviceName() { return deviceName; }
        public void setDeviceName(String deviceName) { this.deviceName = deviceName; }
        public BigDecimal getWheelCircumferenceM() { return wheelCircumferenceM; }
        public void setWheelCircumferenceM(BigDecimal wheelCircumferenceM) { this.wheelCircumferenceM = wheelCircumferenceM; }
        public BigDecimal getFlowCalibrationFactor() { return flowCalibrationFactor; }
        public void setFlowCalibrationFactor(BigDecimal flowCalibrationFactor) { this.flowCalibrationFactor = flowCalibrationFactor; }
    }

    public static class SensorReadingRequest {
        @NotBlank(message = "deviceId is required.")
        @Size(max = 80)
        private String deviceId;

        @NotBlank(message = "readingId is required.")
        @Size(max = 120)
        private String readingId;

        @NotNull(message = "vehicleId is required.")
        private Long vehicleId;

        @Min(0) @Max(500000)
        private long wheelRotations;

        @DecimalMin("0.0") @DecimalMax("500.0")
        private BigDecimal distanceKm;

        @NotNull(message = "fuelConsumedLitres is required.")
        @DecimalMin("0.0") @DecimalMax("50.0")
        private BigDecimal fuelConsumedLitres;

        @NotNull(message = "speedKmph is required.")
        @DecimalMin("0.0") @DecimalMax("350.0")
        private BigDecimal speedKmph;

        @DecimalMin("0.0") @DecimalMax("100.0")
        private BigDecimal fuelLevelPercent;

        private BigDecimal flowRateLph;
        private Integer rssi;
        private String source = "IOT";
        private Instant readingTimestamp;

        public String getDeviceId() { return deviceId; }
        public void setDeviceId(String deviceId) { this.deviceId = deviceId; }
        public String getReadingId() { return readingId; }
        public void setReadingId(String readingId) { this.readingId = readingId; }
        public Long getVehicleId() { return vehicleId; }
        public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
        public long getWheelRotations() { return wheelRotations; }
        public void setWheelRotations(long wheelRotations) { this.wheelRotations = wheelRotations; }
        public BigDecimal getDistanceKm() { return distanceKm; }
        public void setDistanceKm(BigDecimal distanceKm) { this.distanceKm = distanceKm; }
        public BigDecimal getFuelConsumedLitres() { return fuelConsumedLitres; }
        public void setFuelConsumedLitres(BigDecimal fuelConsumedLitres) { this.fuelConsumedLitres = fuelConsumedLitres; }
        public BigDecimal getSpeedKmph() { return speedKmph; }
        public void setSpeedKmph(BigDecimal speedKmph) { this.speedKmph = speedKmph; }
        public BigDecimal getFuelLevelPercent() { return fuelLevelPercent; }
        public void setFuelLevelPercent(BigDecimal fuelLevelPercent) { this.fuelLevelPercent = fuelLevelPercent; }
        public BigDecimal getFlowRateLph() { return flowRateLph; }
        public void setFlowRateLph(BigDecimal flowRateLph) { this.flowRateLph = flowRateLph; }
        public Integer getRssi() { return rssi; }
        public void setRssi(Integer rssi) { this.rssi = rssi; }
        public String getSource() { return source; }
        public void setSource(String source) { this.source = source; }
        public Instant getReadingTimestamp() { return readingTimestamp; }
        public void setReadingTimestamp(Instant readingTimestamp) { this.readingTimestamp = readingTimestamp; }
    }

    public static class SimulateRequest {
        @NotNull(message = "Vehicle is required.")
        private Long vehicleId;

        @Min(0) @Max(50000)
        private long wheelRotations;

        @DecimalMin("0.0") @DecimalMax("5.0")
        private BigDecimal fuelConsumedLitres;

        @DecimalMin("0.0") @DecimalMax("220.0")
        private BigDecimal speedKmph;

        @DecimalMin("0.0") @DecimalMax("100.0")
        private BigDecimal fuelLevelPercent;

        public Long getVehicleId() { return vehicleId; }
        public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
        public long getWheelRotations() { return wheelRotations; }
        public void setWheelRotations(long wheelRotations) { this.wheelRotations = wheelRotations; }
        public BigDecimal getFuelConsumedLitres() { return fuelConsumedLitres; }
        public void setFuelConsumedLitres(BigDecimal fuelConsumedLitres) { this.fuelConsumedLitres = fuelConsumedLitres; }
        public BigDecimal getSpeedKmph() { return speedKmph; }
        public void setSpeedKmph(BigDecimal speedKmph) { this.speedKmph = speedKmph; }
        public BigDecimal getFuelLevelPercent() { return fuelLevelPercent; }
        public void setFuelLevelPercent(BigDecimal fuelLevelPercent) { this.fuelLevelPercent = fuelLevelPercent; }
    }
}

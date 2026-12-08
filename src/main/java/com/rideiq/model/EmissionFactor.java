package com.rideiq.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class EmissionFactor {
    private Long factorId;
    private String fuelType;
    private BigDecimal emissionFactor;
    private String measurementUnit;
    private String source;
    private LocalDate sourceDate;
    private String notes;

    public Long getFactorId() { return factorId; }
    public void setFactorId(Long factorId) { this.factorId = factorId; }
    public String getFuelType() { return fuelType; }
    public void setFuelType(String fuelType) { this.fuelType = fuelType; }
    public BigDecimal getEmissionFactor() { return emissionFactor; }
    public void setEmissionFactor(BigDecimal emissionFactor) { this.emissionFactor = emissionFactor; }
    public String getMeasurementUnit() { return measurementUnit; }
    public void setMeasurementUnit(String measurementUnit) { this.measurementUnit = measurementUnit; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public LocalDate getSourceDate() { return sourceDate; }
    public void setSourceDate(LocalDate sourceDate) { this.sourceDate = sourceDate; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}

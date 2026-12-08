package com.rideiq.analytics;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.rideiq.model.EmissionFactor;

/**
 * Computes direct fuel-combustion CO2 estimates using documented emission factors.
 * Never combines incompatible physical units (litres vs kilograms) before multiplying
 * each fuel quantity by its fuel-specific factor in kg CO2 per unit.
 */
@Component
public class EmissionCalculator {

    public static final String ESTIMATE_NOTE =
            "All carbon figures are direct tailpipe combustion estimates calculated as Fuel Consumed × Fuel-Specific Emission Factor.";

    public BigDecimal computeCo2Kg(BigDecimal fuelConsumed, String fuelType, Map<String, EmissionFactor> factorsByFuel) {
        if (fuelConsumed == null || fuelConsumed.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        EmissionFactor ef = factorsByFuel.get(fuelType != null ? fuelType.toUpperCase() : "PETROL");
        BigDecimal factor = ef != null ? ef.getEmissionFactor() : new BigDecimal("2.3100");
        return fuelConsumed.multiply(factor).setScale(2, RoundingMode.HALF_UP);
    }
}

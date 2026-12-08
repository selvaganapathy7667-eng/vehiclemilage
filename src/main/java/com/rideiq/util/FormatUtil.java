package com.rideiq.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Shared formatting and fuel-unit helpers.
 */
public final class FormatUtil {

    private static final Locale INDIA_LOCALE = Locale.of("en", "IN");

    private FormatUtil() {
    }

    public static String fuelQuantityUnit(String fuelType) {
        return "CNG".equalsIgnoreCase(fuelType) ? "kg" : "L";
    }

    public static String mileageUnit(String fuelType) {
        return "CNG".equalsIgnoreCase(fuelType) ? "km/kg" : "km/L";
    }

    public static String formatInr(BigDecimal amount) {
        if (amount == null) {
            return "₹0.00";
        }
        NumberFormat nf = NumberFormat.getCurrencyInstance(INDIA_LOCALE);
        return nf.format(amount.setScale(2, RoundingMode.HALF_UP));
    }

    public static BigDecimal scale2(BigDecimal val) {
        return val == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : val.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal scale3(BigDecimal val) {
        return val == null ? BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP) : val.setScale(3, RoundingMode.HALF_UP);
    }
}

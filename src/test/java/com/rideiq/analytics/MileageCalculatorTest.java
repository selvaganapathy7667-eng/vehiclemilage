package com.rideiq.analytics;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rideiq.model.FuelRecord;
import com.rideiq.model.Vehicle;

class MileageCalculatorTest {

    private final MileageCalculator calculator = new MileageCalculator();

    @Test
    void computesFullTankMileageAcrossPartialRefills() {
        Vehicle v = new Vehicle();
        v.setVehicleId(1L);
        v.setVehicleName("Pulse 200");
        v.setFuelType("PETROL");
        v.setInitialOdometer(new BigDecimal("1000.00"));

        FuelRecord r1 = fuel(1L, LocalDate.of(2026, 10, 1), "1200", "8.500", "105", true);   // baseline
        FuelRecord r2 = fuel(2L, LocalDate.of(2026, 10, 8), "1400", "4.000", "105", false);  // partial
        FuelRecord r3 = fuel(3L, LocalDate.of(2026, 10, 14), "1550", "3.000", "105", false); // partial
        FuelRecord r4 = fuel(4L, LocalDate.of(2026, 10, 20), "1650", "3.000", "105", true);  // closes interval: 450 km / 10 L = 45.00

        MileageCalculator.VehicleMileageSummary summary = calculator.summarizeVehicle(v, List.of(r1, r2, r3, r4));

        assertThat(summary.validIntervalCount()).isEqualTo(1);
        assertThat(summary.latestMileage()).isEqualByComparingTo("45.00");
        assertThat(summary.averageMileage()).isEqualByComparingTo("45.00");
        assertThat(summary.totalMeasuredDistance()).isEqualByComparingTo("450.00");
        assertThat(summary.totalMeasuredFuel()).isEqualByComparingTo("10.000");
        assertThat(summary.mileageUnit()).isEqualTo("km/L");

        assertThat(summary.intervals().get(0).status()).isEqualTo("BASELINE");
        assertThat(summary.intervals().get(1).status()).isEqualTo("PARTIAL_ACCUMULATING");
        assertThat(summary.intervals().get(2).status()).isEqualTo("PARTIAL_ACCUMULATING");
        assertThat(summary.intervals().get(3).status()).isEqualTo("MEASURED");
        assertThat(summary.intervals().get(3).mileage()).isEqualByComparingTo("45.00");
    }

    @Test
    void handlesZeroDistanceFullTankWithoutDivisionByZero() {
        Vehicle v = new Vehicle();
        v.setVehicleId(2L);
        v.setVehicleName("Eco CNG");
        v.setFuelType("CNG");
        v.setInitialOdometer(new BigDecimal("500.00"));

        FuelRecord r1 = fuel(10L, LocalDate.of(2026, 10, 1), "500", "5.000", "85", true);
        FuelRecord r2 = fuel(11L, LocalDate.of(2026, 10, 1), "500", "1.000", "85", true);
        FuelRecord r3 = fuel(12L, LocalDate.of(2026, 10, 5), "720", "11.000", "85", true); // 220 / 11 = 20.00 km/kg

        MileageCalculator.VehicleMileageSummary summary = calculator.summarizeVehicle(v, List.of(r1, r2, r3));

        assertThat(summary.mileageUnit()).isEqualTo("km/kg");
        assertThat(summary.fuelUnit()).isEqualTo("kg");
        assertThat(summary.validIntervalCount()).isEqualTo(1);
        assertThat(summary.latestMileage()).isEqualByComparingTo("20.00");
    }

    private FuelRecord fuel(Long id, LocalDate date, String odo, String qty, String price, boolean fullTank) {
        FuelRecord f = new FuelRecord();
        f.setRecordId(id);
        f.setVehicleId(1L);
        f.setRefillDate(date);
        f.setOdometerReading(new BigDecimal(odo));
        f.setFuelQuantity(new BigDecimal(qty));
        f.setPricePerUnit(new BigDecimal(price));
        f.setTotalCost(new BigDecimal(qty).multiply(new BigDecimal(price)));
        f.setFullTank(fullTank);
        return f;
    }
}

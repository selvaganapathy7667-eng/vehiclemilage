package com.rideiq.analytics;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import org.springframework.stereotype.Component;

/**
 * Rule-based mileage drop monitoring comparing the latest valid interval
 * against the historical average of previous valid intervals.
 */
@Component
public class MileageDropDetector {

    public record DropAssessment(
            boolean sufficientData,
            String severity, // NORMAL, MODERATE_DROP, SIGNIFICANT_DROP, INSUFFICIENT_DATA
            BigDecimal previousAverageMileage,
            BigDecimal currentMileage,
            BigDecimal dropPercentage,
            String summary,
            List<String> possibleExplanations
    ) {}

    public DropAssessment assess(
            List<MileageCalculator.IntervalResult> measuredIntervals,
            BigDecimal moderateThresholdPct,
            BigDecimal significantThresholdPct,
            String mileageUnit) {

        if (measuredIntervals == null || measuredIntervals.size() < 3) {
            return new DropAssessment(
                    false,
                    "INSUFFICIENT_DATA",
                    null,
                    measuredIntervals != null && !measuredIntervals.isEmpty()
                            ? measuredIntervals.get(measuredIntervals.size() - 1).mileage() : null,
                    null,
                    "At least 3 completed full-tank intervals are required before evaluating mileage drop trends.",
                    List.of()
            );
        }

        MileageCalculator.IntervalResult latest = measuredIntervals.get(measuredIntervals.size() - 1);
        List<MileageCalculator.IntervalResult> previous = measuredIntervals.subList(0, measuredIntervals.size() - 1);

        BigDecimal prevDist = previous.stream()
                .map(MileageCalculator.IntervalResult::distanceTravelled)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal prevFuel = previous.stream()
                .map(MileageCalculator.IntervalResult::fuelConsumed)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (prevFuel.compareTo(BigDecimal.ZERO) <= 0) {
            return new DropAssessment(false, "INSUFFICIENT_DATA", null, latest.mileage(), null,
                    "Previous intervals have zero fuel consumed.", List.of());
        }

        BigDecimal prevAvg = prevDist.divide(prevFuel, 2, RoundingMode.HALF_UP);
        BigDecimal current = latest.mileage();
        BigDecimal dropPct = prevAvg.subtract(current)
                .divide(prevAvg, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal modThresh = moderateThresholdPct != null ? moderateThresholdPct : new BigDecimal("10.00");
        BigDecimal sigThresh = significantThresholdPct != null ? significantThresholdPct : new BigDecimal("20.00");

        if (dropPct.compareTo(sigThresh) >= 0) {
            return new DropAssessment(
                    true,
                    "SIGNIFICANT_DROP",
                    prevAvg,
                    current,
                    dropPct,
                    String.format("Significant mileage drop of %.1f%% detected (%.2f %s vs historical %.2f %s).",
                            dropPct, current, mileageUnit, prevAvg, mileageUnit),
                    generalExplanations()
            );
        }

        if (dropPct.compareTo(modThresh) >= 0) {
            return new DropAssessment(
                    true,
                    "MODERATE_DROP",
                    prevAvg,
                    current,
                    dropPct,
                    String.format("Moderate mileage drop of %.1f%% observed (%.2f %s vs historical %.2f %s).",
                            dropPct, current, mileageUnit, prevAvg, mileageUnit),
                    generalExplanations()
            );
        }

        return new DropAssessment(
                true,
                "NORMAL",
                prevAvg,
                current,
                dropPct,
                String.format("Latest mileage (%.2f %s) is within normal variation compared to your historical %.2f %s average.",
                        current, mileageUnit, prevAvg, mileageUnit),
                List.of()
        );
    }

    private List<String> generalExplanations() {
        return List.of(
                "Heavier stop-and-go city traffic or extended idling",
                "Frequent hard acceleration or higher cruising speeds",
                "Under-inflated tyres increasing rolling resistance",
                "Higher passenger or cargo load on recent trips",
                "Overdue routine servicing (such as air filter cleaning or chain lubrication)",
                "Note: Fuel records alone cannot diagnose mechanical faults; inspect your vehicle if the drop persists."
        );
    }
}

package com.rideiq.analytics;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.rideiq.model.MaintenanceRecord;
import com.rideiq.model.Vehicle;

/**
 * Deterministic 0-100 Vehicle Efficiency Score calculator.
 *
 * Model:
 * - Target Mileage Attainment: 40 points
 * - Mileage Consistency (low variance): 25 points
 * - Maintenance Compliance (no overdue services): 20 points
 * - Recent Mileage Trend: 15 points
 *
 * Disclaimer: Application-defined analytics indicator, not a certified vehicle health assessment.
 */
@Component
public class EfficiencyScoreCalculator {

    public static final String DISCLAIMER =
            "RideIQ Efficiency Score is an application-defined analytics indicator based on your logged fuel and service records, not a certified mechanical or vehicle health assessment.";

    public record ScoreComponent(
            String name,
            double earnedPoints,
            double maxPoints,
            String explanation
    ) {}

    public record EfficiencyScoreResult(
            Long vehicleId,
            String vehicleName,
            boolean sufficientData,
            Integer overallScore,
            String classification, // EXCELLENT, GOOD, MODERATE, NEEDS_ATTENTION, INSUFFICIENT_DATA
            List<ScoreComponent> components,
            List<String> suggestions,
            String disclaimer
    ) {}

    public EfficiencyScoreResult evaluate(
            Vehicle vehicle,
            MileageCalculator.VehicleMileageSummary summary,
            List<MaintenanceRecord> maintenanceRecords) {

        if (summary.validIntervalCount() < 2 || summary.averageMileage() == null) {
            return new EfficiencyScoreResult(
                    vehicle.getVehicleId(),
                    vehicle.getVehicleName(),
                    false,
                    null,
                    "INSUFFICIENT_DATA",
                    List.of(),
                    List.of("Log at least two completed full-tank intervals to unlock your Efficiency Score."),
                    DISCLAIMER
            );
        }

        // 1. Mileage performance vs user-defined target (40 points)
        double target = vehicle.getTargetMileage().doubleValue();
        double actual = summary.averageMileage().doubleValue();
        double ratio = target > 0 ? Math.min(1.0, actual / target) : 0.0;
        double targetPoints = round1(40.0 * ratio);
        String targetExpl = String.format("Measured average %.2f %s vs your target %.2f %s (%.0f%% attainment).",
                actual, summary.mileageUnit(), target, summary.mileageUnit(), (actual / Math.max(0.01, target)) * 100.0);

        // 2. Mileage consistency (25 points)
        double consistencyPct = summary.consistencyScorePct() != null ? summary.consistencyScorePct().doubleValue() : 70.0;
        // Map 50%-100% consistency smoothly to 0-25 pts
        double consistencyNorm = Math.max(0.0, Math.min(1.0, (consistencyPct - 50.0) / 50.0));
        double consistencyPoints = round1(25.0 * consistencyNorm);
        String consistencyExpl = String.format("Interval-to-interval stability index is %.1f%%.", consistencyPct);

        // 3. Maintenance compliance (20 points)
        LocalDate today = LocalDate.now();
        long overdueCount = maintenanceRecords.stream()
                .filter(m -> !"COMPLETED".equalsIgnoreCase(m.getStatus()))
                .filter(m -> (m.getNextServiceDate() != null && m.getNextServiceDate().isBefore(today))
                        || (m.getNextServiceOdometer() != null && summary.latestOdometer() != null
                            && summary.latestOdometer().compareTo(m.getNextServiceOdometer()) > 0))
                .count();
        long dueSoonCount = maintenanceRecords.stream()
                .filter(m -> !"COMPLETED".equalsIgnoreCase(m.getStatus()))
                .filter(m -> m.getNextServiceDate() != null
                        && !m.getNextServiceDate().isBefore(today)
                        && !m.getNextServiceDate().isAfter(today.plusDays(14)))
                .count();
        double maintPoints = Math.max(0.0, 20.0 - (overdueCount * 7.0) - (dueSoonCount * 2.0));
        maintPoints = round1(maintPoints);
        String maintExpl = overdueCount == 0
                ? (dueSoonCount == 0 ? "No overdue or imminent maintenance tasks." : dueSoonCount + " maintenance task(s) due within 14 days.")
                : overdueCount + " overdue maintenance item(s) detected.";

        // 4. Recent mileage trend (15 points)
        double trendPoints = switch (summary.trendDirection()) {
            case "IMPROVING" -> 15.0;
            case "STABLE" -> 11.5;
            case "DECLINING" -> 5.0;
            default -> 10.0;
        };
        String trendExpl = "Recent fuel interval trend is classified as " + summary.trendDirection().replace('_', ' ').toLowerCase() + ".";

        int overall = (int) Math.round(targetPoints + consistencyPoints + maintPoints + trendPoints);
        overall = Math.max(0, Math.min(100, overall));

        String classification;
        if (overall >= 90) classification = "EXCELLENT";
        else if (overall >= 75) classification = "GOOD";
        else if (overall >= 60) classification = "MODERATE";
        else classification = "NEEDS_ATTENTION";

        List<String> suggestions = new ArrayList<>();
        if (targetPoints < 34.0) {
            suggestions.add("Check tyre pressure and practice smooth throttle transitions to move closer to your target mileage.");
        }
        if (consistencyPoints < 18.0) {
            suggestions.add("Mileage fluctuates significantly across refills; logging exact full-tank cutoffs improves consistency.");
        }
        if (overdueCount > 0) {
            suggestions.add("Complete overdue maintenance tasks and update their status to restore your compliance score.");
        }
        if ("DECLINING".equals(summary.trendDirection())) {
            suggestions.add("Recent mileage is trending downward; review recent traffic routes, load, and routine service intervals.");
        }
        if (suggestions.isEmpty()) {
            suggestions.add("Great efficiency profile! Keep logging full-tank refills and timely services to maintain this score.");
        }

        List<ScoreComponent> components = List.of(
                new ScoreComponent("Target Mileage Performance", targetPoints, 40.0, targetExpl),
                new ScoreComponent("Mileage Consistency", consistencyPoints, 25.0, consistencyExpl),
                new ScoreComponent("Maintenance Compliance", maintPoints, 20.0, maintExpl),
                new ScoreComponent("Recent Mileage Trend", trendPoints, 15.0, trendExpl)
        );

        return new EfficiencyScoreResult(
                vehicle.getVehicleId(),
                vehicle.getVehicleName(),
                true,
                overall,
                classification,
                components,
                suggestions,
                DISCLAIMER
        );
    }

    private double round1(double val) {
        return BigDecimal.valueOf(val).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }
}

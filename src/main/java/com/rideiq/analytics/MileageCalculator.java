package com.rideiq.analytics;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Component;

import com.rideiq.datastructure.ArrayManager;
import com.rideiq.model.FuelRecord;
import com.rideiq.model.Mileage;
import com.rideiq.model.Refuel;
import com.rideiq.model.Vehicle;
import com.rideiq.util.FormatUtil;

/**
 * Implements exact Full-Tank-to-Full-Tank mileage calculations using native Java arrays
 * (Refuel[] and Mileage[] managed by ArrayManager) without ArrayList or HashMap in core logic.
 */
@Component
public class MileageCalculator {

    private static final Comparator<Refuel> REFUEL_CHRONOLOGICAL = Comparator
            .comparing(Refuel::getRefillDate)
            .thenComparing(Refuel::getOdometerReading)
            .thenComparing(r -> r.getRefuelId() != null ? r.getRefuelId() : 0L);

    public record IntervalResult(
            Long recordId,
            Long vehicleId,
            LocalDate refillDate,
            BigDecimal odometerReading,
            BigDecimal distanceTravelled,
            BigDecimal fuelConsumed,
            BigDecimal intervalCost,
            BigDecimal mileage,
            BigDecimal costPerKm,
            String status // BASELINE, MEASURED, PARTIAL_ACCUMULATING
    ) {}

    public record VehicleMileageSummary(
            Long vehicleId,
            String vehicleName,
            String fuelType,
            String fuelUnit,
            String mileageUnit,
            BigDecimal latestMileage,
            BigDecimal averageMileage,
            BigDecimal highestMileage,
            BigDecimal lowestMileage,
            BigDecimal consistencyScorePct,
            String trendDirection, // IMPROVING, STABLE, DECLINING, INSUFFICIENT_DATA
            BigDecimal totalMeasuredDistance,
            BigDecimal totalMeasuredFuel,
            BigDecimal totalFuelConsumed,
            BigDecimal totalFuelCost,
            BigDecimal averageCostPerKm,
            BigDecimal latestOdometer,
            String bestMonth,
            BigDecimal bestMonthMileage,
            String worstMonth,
            BigDecimal worstMonthMileage,
            int validIntervalCount,
            List<IntervalResult> intervals
    ) {}

    /**
     * Compatibility adapter for existing callers passing List<FuelRecord>.
     */
    public List<IntervalResult> computeIntervals(List<FuelRecord> chronologicalRecords) {
        ArrayManager<Refuel> refuelArray = toRefuelArray(chronologicalRecords);
        IntervalResult[] out = computeIntervalsArray(refuelArray);
        return Arrays.asList(out);
    }

    /**
     * Native array implementation: sorts Refuel[] with insertionSort and traverses to compute intervals.
     */
    public IntervalResult[] computeIntervalsArray(ArrayManager<Refuel> refuels) {
        if (refuels == null || refuels.isEmpty()) {
            return new IntervalResult[0];
        }
        refuels.insertionSort(REFUEL_CHRONOLOGICAL);

        IntervalResult[] results = new IntervalResult[refuels.size()];
        Refuel baselineFullTank = null;
        BigDecimal accumulatedFuel = BigDecimal.ZERO;
        BigDecimal accumulatedCost = BigDecimal.ZERO;

        for (int i = 0; i < refuels.size(); i++) {
            Refuel rec = refuels.get(i);
            if (baselineFullTank == null) {
                if (rec.isFullTank()) {
                    baselineFullTank = rec;
                    results[i] = new IntervalResult(
                            rec.getRefuelId(), rec.getVehicleId(), rec.getRefillDate(),
                            rec.getOdometerReading(), null, null, null, null, null, "BASELINE");
                } else {
                    results[i] = new IntervalResult(
                            rec.getRefuelId(), rec.getVehicleId(), rec.getRefillDate(),
                            rec.getOdometerReading(), null, null, null, null, null, "PARTIAL_ACCUMULATING");
                }
                continue;
            }

            accumulatedFuel = accumulatedFuel.add(rec.getFuelQuantity());
            accumulatedCost = accumulatedCost.add(rec.getTotalCost());

            if (!rec.isFullTank()) {
                results[i] = new IntervalResult(
                        rec.getRefuelId(), rec.getVehicleId(), rec.getRefillDate(),
                        rec.getOdometerReading(), null, null, null, null, null, "PARTIAL_ACCUMULATING");
                continue;
            }

            BigDecimal distance = rec.getOdometerReading().subtract(baselineFullTank.getOdometerReading());
            if (distance.compareTo(BigDecimal.ZERO) > 0 && accumulatedFuel.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal mileage = distance.divide(accumulatedFuel, 2, RoundingMode.HALF_UP);
                BigDecimal costPerKm = accumulatedCost.divide(distance, 2, RoundingMode.HALF_UP);
                results[i] = new IntervalResult(
                        rec.getRefuelId(), rec.getVehicleId(), rec.getRefillDate(),
                        rec.getOdometerReading(),
                        FormatUtil.scale2(distance),
                        FormatUtil.scale3(accumulatedFuel),
                        FormatUtil.scale2(accumulatedCost),
                        mileage,
                        costPerKm,
                        "MEASURED");
                baselineFullTank = rec;
                accumulatedFuel = BigDecimal.ZERO;
                accumulatedCost = BigDecimal.ZERO;
            } else {
                baselineFullTank = rec;
                accumulatedFuel = BigDecimal.ZERO;
                accumulatedCost = BigDecimal.ZERO;
                results[i] = new IntervalResult(
                        rec.getRefuelId(), rec.getVehicleId(), rec.getRefillDate(),
                        rec.getOdometerReading(), null, null, null, null, null, "BASELINE");
            }
        }
        return results;
    }

    public VehicleMileageSummary summarizeVehicle(Vehicle vehicle, List<FuelRecord> chronologicalRecords) {
        ArrayManager<Refuel> refuelArray = toRefuelArray(chronologicalRecords);
        return summarizeVehicleArray(vehicle, refuelArray);
    }

    /**
     * Native array summarization using Refuel[] and Mileage[] without collection classes.
     */
    public VehicleMileageSummary summarizeVehicleArray(Vehicle vehicle, ArrayManager<Refuel> refuels) {
        IntervalResult[] intervals = computeIntervalsArray(refuels);

        // Store measured intervals in native Mileage[] via ArrayManager
        ArrayManager<Mileage> measuredMileages = new ArrayManager<>(new Mileage[Math.max(16, intervals.length)]);
        String unit = FormatUtil.mileageUnit(vehicle.getFuelType());

        BigDecimal totalDist = BigDecimal.ZERO;
        BigDecimal totalMeasuredFuel = BigDecimal.ZERO;
        BigDecimal totalMeasuredCost = BigDecimal.ZERO;

        for (IntervalResult ir : intervals) {
            if ("MEASURED".equals(ir.status()) && ir.mileage() != null) {
                Mileage m = new Mileage();
                m.setMileageId(ir.recordId());
                m.setVehicleId(vehicle.getVehicleId());
                m.setUserId(vehicle.getUserId());
                m.setRecordDate(ir.refillDate());
                m.setDistanceKm(ir.distanceTravelled());
                m.setFuelConsumed(ir.fuelConsumed());
                m.setMileageValue(ir.mileage());
                m.setMileageUnit(unit);
                m.setCostPerKm(ir.costPerKm());
                m.setStatus("MEASURED");
                measuredMileages.insert(m);

                totalDist = totalDist.add(ir.distanceTravelled());
                totalMeasuredFuel = totalMeasuredFuel.add(ir.fuelConsumed());
                totalMeasuredCost = totalMeasuredCost.add(ir.intervalCost());
            }
        }

        BigDecimal totalFuelAll = BigDecimal.ZERO;
        BigDecimal totalCostAll = BigDecimal.ZERO;
        BigDecimal latestOdo = vehicle.getInitialOdometer();

        for (int i = 0; i < refuels.size(); i++) {
            Refuel r = refuels.get(i);
            totalFuelAll = totalFuelAll.add(r.getFuelQuantity());
            totalCostAll = totalCostAll.add(r.getTotalCost());
            if (latestOdo == null || r.getOdometerReading().compareTo(latestOdo) > 0) {
                latestOdo = r.getOdometerReading();
            }
        }

        // Exact average = total valid distance / corresponding fuel consumption
        BigDecimal avgMileage = totalMeasuredFuel.compareTo(BigDecimal.ZERO) > 0
                ? totalDist.divide(totalMeasuredFuel, 2, RoundingMode.HALF_UP)
                : null;
        BigDecimal avgCostPerKm = totalDist.compareTo(BigDecimal.ZERO) > 0
                ? totalMeasuredCost.divide(totalDist, 2, RoundingMode.HALF_UP)
                : null;

        int mCount = measuredMileages.size();
        BigDecimal latestMileage = mCount == 0 ? null : measuredMileages.get(mCount - 1).getMileageValue();
        Mileage minM = measuredMileages.min(Comparator.comparing(Mileage::getMileageValue));
        Mileage maxM = measuredMileages.max(Comparator.comparing(Mileage::getMileageValue));
        BigDecimal lowestMileage = minM != null ? minM.getMileageValue() : null;
        BigDecimal highestMileage = maxM != null ? maxM.getMileageValue() : null;

        BigDecimal consistencyPct = computeConsistency(measuredMileages);
        String trend = computeTrendDirection(measuredMileages);

        // Monthly aggregation using fixed parallel arrays
        String[] monthKeys = new String[Math.max(1, mCount)];
        BigDecimal[] monthDist = new BigDecimal[Math.max(1, mCount)];
        BigDecimal[] monthFuel = new BigDecimal[Math.max(1, mCount)];
        int monthLen = 0;

        for (int i = 0; i < mCount; i++) {
            Mileage m = measuredMileages.get(i);
            String ym = YearMonth.from(m.getRecordDate()).toString();
            int found = -1;
            for (int k = 0; k < monthLen; k++) {
                if (monthKeys[k].equals(ym)) {
                    found = k;
                    break;
                }
            }
            if (found >= 0) {
                monthDist[found] = monthDist[found].add(m.getDistanceKm());
                monthFuel[found] = monthFuel[found].add(m.getFuelConsumed());
            } else {
                monthKeys[monthLen] = ym;
                monthDist[monthLen] = m.getDistanceKm();
                monthFuel[monthLen] = m.getFuelConsumed();
                monthLen++;
            }
        }

        String bestMonth = null;
        BigDecimal bestMonthMileage = null;
        String worstMonth = null;
        BigDecimal worstMonthMileage = null;
        for (int k = 0; k < monthLen; k++) {
            if (monthFuel[k].compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal mAvg = monthDist[k].divide(monthFuel[k], 2, RoundingMode.HALF_UP);
                if (bestMonthMileage == null || mAvg.compareTo(bestMonthMileage) > 0) {
                    bestMonthMileage = mAvg;
                    bestMonth = monthKeys[k];
                }
                if (worstMonthMileage == null || mAvg.compareTo(worstMonthMileage) < 0) {
                    worstMonthMileage = mAvg;
                    worstMonth = monthKeys[k];
                }
            }
        }

        return new VehicleMileageSummary(
                vehicle.getVehicleId(),
                vehicle.getVehicleName(),
                vehicle.getFuelType(),
                FormatUtil.fuelQuantityUnit(vehicle.getFuelType()),
                unit,
                latestMileage,
                avgMileage,
                highestMileage,
                lowestMileage,
                consistencyPct,
                trend,
                FormatUtil.scale2(totalDist),
                FormatUtil.scale3(totalMeasuredFuel),
                FormatUtil.scale3(totalFuelAll),
                FormatUtil.scale2(totalCostAll),
                avgCostPerKm,
                FormatUtil.scale2(latestOdo),
                bestMonth,
                bestMonthMileage,
                worstMonth,
                worstMonthMileage,
                mCount,
                Arrays.asList(intervals)
        );
    }

    private ArrayManager<Refuel> toRefuelArray(List<FuelRecord> records) {
        int cap = records == null ? 16 : Math.max(16, records.size());
        ArrayManager<Refuel> arr = new ArrayManager<>(new Refuel[cap]);
        if (records != null) {
            for (FuelRecord f : records) {
                arr.insert(Refuel.fromFuelRecord(f));
            }
        }
        return arr;
    }

    private BigDecimal computeConsistency(ArrayManager<Mileage> measured) {
        int n = measured.size();
        if (n < 2) {
            return null;
        }
        double mean = measured.average(m -> m.getMileageValue().doubleValue());
        if (mean <= 0) {
            return null;
        }
        double sumSq = 0.0;
        for (int i = 0; i < n; i++) {
            double diff = measured.get(i).getMileageValue().doubleValue() - mean;
            sumSq += diff * diff;
        }
        double cv = Math.sqrt(sumSq / n) / mean;
        double score = Math.max(0.0, Math.min(100.0, (1.0 - cv) * 100.0));
        return BigDecimal.valueOf(score).setScale(1, RoundingMode.HALF_UP);
    }

    private String computeTrendDirection(ArrayManager<Mileage> measured) {
        int n = measured.size();
        if (n < 3) {
            return "INSUFFICIENT_DATA";
        }
        int split = Math.max(1, n - 2);
        double earlierSum = 0.0;
        for (int i = 0; i < split; i++) {
            earlierSum += measured.get(i).getMileageValue().doubleValue();
        }
        double earlierAvg = earlierSum / split;

        double recentSum = 0.0;
        for (int i = split; i < n; i++) {
            recentSum += measured.get(i).getMileageValue().doubleValue();
        }
        double recentAvg = recentSum / (n - split);

        if (earlierAvg <= 0) {
            return "STABLE";
        }
        double changePct = ((recentAvg - earlierAvg) / earlierAvg) * 100.0;
        if (changePct >= 5.0) return "IMPROVING";
        if (changePct <= -5.0) return "DECLINING";
        return "STABLE";
    }
}

package com.rideiq.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;

import com.rideiq.analytics.EmissionCalculator;
import com.rideiq.dao.EmissionFactorDao;
import com.rideiq.dao.FuelRecordDao;
import com.rideiq.dao.VehicleDao;
import com.rideiq.model.EmissionFactor;
import com.rideiq.model.FuelRecord;
import com.rideiq.model.Vehicle;
import com.rideiq.util.FormatUtil;

@Service
public class EmissionService {

    private final VehicleDao vehicleDao;
    private final FuelRecordDao fuelRecordDao;
    private final EmissionFactorDao emissionFactorDao;
    private final EmissionCalculator emissionCalculator;

    public EmissionService(
            VehicleDao vehicleDao,
            FuelRecordDao fuelRecordDao,
            EmissionFactorDao emissionFactorDao,
            EmissionCalculator emissionCalculator) {
        this.vehicleDao = vehicleDao;
        this.fuelRecordDao = fuelRecordDao;
        this.emissionFactorDao = emissionFactorDao;
        this.emissionCalculator = emissionCalculator;
    }

    public Map<String, Object> getEmissionsReport(Long userId, Long vehicleId) {
        List<EmissionFactor> factorList = emissionFactorDao.findAll();
        Map<String, EmissionFactor> factors = new LinkedHashMap<>();
        factorList.forEach(f -> factors.put(f.getFuelType().toUpperCase(), f));

        List<Vehicle> vehicles = vehicleDao.findByUserId(userId, null, null, null);
        if (vehicleId != null) {
            vehicles = vehicles.stream().filter(v -> v.getVehicleId().equals(vehicleId)).toList();
        }
        Map<Long, Vehicle> vehicleMap = new LinkedHashMap<>();
        vehicles.forEach(v -> vehicleMap.put(v.getVehicleId(), v));

        List<FuelRecord> records = fuelRecordDao.findAllByUser(userId).stream()
                .filter(r -> vehicleMap.containsKey(r.getVehicleId()))
                .toList();

        LocalDate now = LocalDate.now();
        BigDecimal totalCo2Kg = BigDecimal.ZERO;
        BigDecimal monthlyCo2Kg = BigDecimal.ZERO;
        BigDecimal yearlyCo2Kg = BigDecimal.ZERO;

        Map<Long, BigDecimal> co2ByVehicle = new LinkedHashMap<>();
        Map<Long, BigDecimal> fuelByVehicle = new LinkedHashMap<>();
        Map<YearMonth, BigDecimal> monthlyTrend = new TreeMap<>();

        for (FuelRecord r : records) {
            Vehicle v = vehicleMap.get(r.getVehicleId());
            BigDecimal co2 = emissionCalculator.computeCo2Kg(r.getFuelQuantity(), v.getFuelType(), factors);
            totalCo2Kg = totalCo2Kg.add(co2);

            if (r.getRefillDate().getYear() == now.getYear()) {
                yearlyCo2Kg = yearlyCo2Kg.add(co2);
                if (r.getRefillDate().getMonthValue() == now.getMonthValue()) {
                    monthlyCo2Kg = monthlyCo2Kg.add(co2);
                }
            }

            co2ByVehicle.merge(v.getVehicleId(), co2, BigDecimal::add);
            fuelByVehicle.merge(v.getVehicleId(), r.getFuelQuantity(), BigDecimal::add);
            monthlyTrend.merge(YearMonth.from(r.getRefillDate()), co2, BigDecimal::add);
        }

        List<Map<String, Object>> vehicleBreakdown = new ArrayList<>();
        for (Vehicle v : vehicles) {
            BigDecimal co2 = co2ByVehicle.getOrDefault(v.getVehicleId(), BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
            BigDecimal fuel = fuelByVehicle.getOrDefault(v.getVehicleId(), BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
            EmissionFactor ef = factors.get(v.getFuelType().toUpperCase());

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("vehicleId", v.getVehicleId());
            row.put("vehicleName", v.getVehicleName());
            row.put("fuelType", v.getFuelType());
            row.put("fuelConsumed", fuel);
            row.put("fuelUnit", FormatUtil.fuelQuantityUnit(v.getFuelType()));
            row.put("emissionFactor", ef != null ? ef.getEmissionFactor() : new BigDecimal("2.3100"));
            row.put("factorUnit", ef != null ? ef.getMeasurementUnit() : "kg CO2/L");
            row.put("estimatedCo2Kg", co2);
            // 10% efficiency improvement potential reduction
            row.put("potential10PctReductionKg", co2.multiply(new BigDecimal("0.10")).setScale(2, RoundingMode.HALF_UP));
            vehicleBreakdown.add(row);
        }

        List<Map<String, Object>> trendPoints = monthlyTrend.entrySet().stream().map(e -> {
            Map<String, Object> pt = new LinkedHashMap<>();
            pt.put("month", e.getKey().toString());
            pt.put("estimatedCo2Kg", e.getValue().setScale(2, RoundingMode.HALF_UP));
            return pt;
        }).toList();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("disclaimer", EmissionCalculator.ESTIMATE_NOTE);
        res.put("totalEstimatedCo2Kg", totalCo2Kg.setScale(2, RoundingMode.HALF_UP));
        res.put("monthlyEstimatedCo2Kg", monthlyCo2Kg.setScale(2, RoundingMode.HALF_UP));
        res.put("yearlyEstimatedCo2Kg", yearlyCo2Kg.setScale(2, RoundingMode.HALF_UP));
        res.put("potential10PctAnnualSavingKg", yearlyCo2Kg.multiply(new BigDecimal("0.10")).setScale(2, RoundingMode.HALF_UP));
        res.put("vehicleComparison", vehicleBreakdown);
        res.put("monthlyTrend", trendPoints);
        res.put("emissionFactors", factorList);
        res.put("suggestions", List.of(
                "Maintain manufacturer-recommended tyre pressure to cut rolling resistance and reduce fuel burn.",
                "Switch off the engine during traffic waits exceeding 30–45 seconds.",
                "Combine short cold-start errands into single trips when possible.",
                "Keep air filters and spark plugs maintained according to your vehicle schedule."
        ));
        return res;
    }
}

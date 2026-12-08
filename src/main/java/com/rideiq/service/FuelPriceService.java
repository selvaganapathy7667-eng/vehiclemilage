package com.rideiq.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.rideiq.dao.FuelRecordDao;
import com.rideiq.dao.VehicleDao;
import com.rideiq.model.FuelRecord;
import com.rideiq.model.Vehicle;
import com.rideiq.util.FormatUtil;

/**
 * Historical fuel station price comparison based strictly on user's actual recorded fuel refills.
 * Never invents fuel station prices and never labels historical prices as live prices.
 */
@Service
public class FuelPriceService {

    private final FuelRecordDao fuelRecordDao;
    private final VehicleDao vehicleDao;

    public FuelPriceService(FuelRecordDao fuelRecordDao, VehicleDao vehicleDao) {
        this.fuelRecordDao = fuelRecordDao;
        this.vehicleDao = vehicleDao;
    }

    public Map<String, Object> comparePrices(
            Long userId, String fuelTypeFilter, String locationFilter, LocalDate fromDate, LocalDate toDate) {

        Map<Long, Vehicle> vehicleMap = new LinkedHashMap<>();
        vehicleDao.findByUserId(userId, null, null, null).forEach(v -> vehicleMap.put(v.getVehicleId(), v));

        List<FuelRecord> records = fuelRecordDao.findAllByUser(userId).stream()
                .filter(r -> r.getFuelStation() != null && !r.getFuelStation().isBlank())
                .filter(r -> fromDate == null || !r.getRefillDate().isBefore(fromDate))
                .filter(r -> toDate == null || !r.getRefillDate().isAfter(toDate))
                .filter(r -> {
                    Vehicle v = vehicleMap.get(r.getVehicleId());
                    if (fuelTypeFilter == null || fuelTypeFilter.isBlank() || "ALL".equalsIgnoreCase(fuelTypeFilter)) {
                        return true;
                    }
                    return v != null && fuelTypeFilter.equalsIgnoreCase(v.getFuelType());
                })
                .filter(r -> {
                    if (locationFilter == null || locationFilter.isBlank()) return true;
                    String loc = r.getStationLocation() != null ? r.getStationLocation().toLowerCase() : "";
                    return loc.contains(locationFilter.trim().toLowerCase());
                })
                .toList();

        Map<String, List<FuelRecord>> byStation = new LinkedHashMap<>();
        for (FuelRecord r : records) {
            Vehicle v = vehicleMap.get(r.getVehicleId());
            String ft = v != null ? v.getFuelType() : "PETROL";
            String loc = r.getStationLocation() != null ? r.getStationLocation() : "";
            String key = r.getFuelStation().trim() + "||" + loc.trim() + "||" + ft;
            byStation.computeIfAbsent(key, k -> new ArrayList<>()).add(r);
        }

        List<Map<String, Object>> stationComparisons = new ArrayList<>();
        for (Map.Entry<String, List<FuelRecord>> e : byStation.entrySet()) {
            String[] parts = e.getKey().split("\\|\\|", -1);
            List<FuelRecord> list = e.getValue();
            BigDecimal avg = list.stream().map(FuelRecord::getPricePerUnit)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(list.size()), 2, RoundingMode.HALF_UP);
            BigDecimal min = list.stream().map(FuelRecord::getPricePerUnit).min(BigDecimal::compareTo).orElse(avg);
            BigDecimal max = list.stream().map(FuelRecord::getPricePerUnit).max(BigDecimal::compareTo).orElse(avg);
            FuelRecord latest = list.stream().max(Comparator.comparing(FuelRecord::getRefillDate)).orElse(list.get(0));

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("stationName", parts[0]);
            row.put("location", parts[1].isBlank() ? "Unspecified" : parts[1]);
            row.put("fuelType", parts[2]);
            row.put("unit", "₹/" + FormatUtil.fuelQuantityUnit(parts[2]));
            row.put("averagePrice", avg);
            row.put("minPrice", min);
            row.put("maxPrice", max);
            row.put("latestRecordedPrice", latest.getPricePerUnit());
            row.put("latestRecordedDate", latest.getRefillDate());
            row.put("refillCount", list.size());
            stationComparisons.add(row);
        }

        stationComparisons.sort(Comparator.comparing(m -> (BigDecimal) m.get("averagePrice")));

        Map<String, Object> cheapest = stationComparisons.isEmpty() ? null : stationComparisons.get(0);
        Map<String, Object> mostExpensive = stationComparisons.isEmpty() ? null
                : stationComparisons.get(stationComparisons.size() - 1);

        BigDecimal overallAvg = records.isEmpty() ? null
                : records.stream().map(FuelRecord::getPricePerUnit)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(records.size()), 2, RoundingMode.HALF_UP);

        BigDecimal potentialSavingsPer10Units = null;
        if (cheapest != null && mostExpensive != null) {
            BigDecimal diff = ((BigDecimal) mostExpensive.get("averagePrice"))
                    .subtract((BigDecimal) cheapest.get("averagePrice"));
            potentialSavingsPer10Units = diff.multiply(BigDecimal.TEN).setScale(2, RoundingMode.HALF_UP);
        }

        List<Map<String, Object>> priceHistory = records.stream()
                .sorted(Comparator.comparing(FuelRecord::getRefillDate))
                .map(r -> {
                    Vehicle v = vehicleMap.get(r.getVehicleId());
                    String ft = v != null ? v.getFuelType() : "PETROL";
                    Map<String, Object> pt = new LinkedHashMap<>();
                    pt.put("date", r.getRefillDate());
                    pt.put("station", r.getFuelStation());
                    pt.put("location", r.getStationLocation());
                    pt.put("fuelType", ft);
                    pt.put("pricePerUnit", r.getPricePerUnit());
                    return pt;
                }).toList();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("disclaimer", "Historical comparison only: prices reflect the exact dates recorded in your fuel history, not live station rates.");
        res.put("recordCount", records.size());
        res.put("averageRecordedPrice", overallAvg);
        res.put("cheapestStation", cheapest);
        res.put("mostExpensiveStation", mostExpensive);
        res.put("potentialSavingsPer10Units", potentialSavingsPer10Units);
        res.put("stations", stationComparisons);
        res.put("priceHistory", priceHistory);
        return res;
    }
}

package com.rideiq.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.rideiq.analytics.MileageCalculator;
import com.rideiq.analytics.MileageDropDetector;
import com.rideiq.dao.FuelRecordDao;
import com.rideiq.dao.UserPreferenceDao;
import com.rideiq.dao.VehicleDao;
import com.rideiq.model.FuelRecord;
import com.rideiq.model.UserPreference;
import com.rideiq.model.Vehicle;
import com.rideiq.util.FormatUtil;

@Service
public class MileageService {

    private final VehicleDao vehicleDao;
    private final FuelRecordDao fuelRecordDao;
    private final MileageCalculator mileageCalculator;
    private final MileageDropDetector mileageDropDetector;
    private final UserPreferenceDao preferenceDao;

    public MileageService(
            VehicleDao vehicleDao,
            FuelRecordDao fuelRecordDao,
            MileageCalculator mileageCalculator,
            MileageDropDetector mileageDropDetector,
            UserPreferenceDao preferenceDao) {
        this.vehicleDao = vehicleDao;
        this.fuelRecordDao = fuelRecordDao;
        this.mileageCalculator = mileageCalculator;
        this.mileageDropDetector = mileageDropDetector;
        this.preferenceDao = preferenceDao;
    }

    public Map<String, Object> getAnalytics(Long userId, Long vehicleId, LocalDate fromDate, LocalDate toDate) {
        List<Vehicle> vehicles = vehicleDao.findByUserId(userId, null, null, null);
        UserPreference pref = preferenceDao.getOrCreateDefault(userId);

        List<Vehicle> targetVehicles = vehicleId == null
                ? vehicles
                : vehicles.stream().filter(v -> v.getVehicleId().equals(vehicleId)).toList();

        List<Map<String, Object>> vehicleAnalytics = new ArrayList<>();
        for (Vehicle v : targetVehicles) {
            List<FuelRecord> rawRecords = fuelRecordDao.findByVehicleChronological(v.getVehicleId(), userId);
            List<FuelRecord> filtered = rawRecords.stream()
                    .filter(r -> fromDate == null || !r.getRefillDate().isBefore(fromDate))
                    .filter(r -> toDate == null || !r.getRefillDate().isAfter(toDate))
                    .toList();

            MileageCalculator.VehicleMileageSummary summary = mileageCalculator.summarizeVehicle(v, filtered);
            List<MileageCalculator.IntervalResult> measured = summary.intervals().stream()
                    .filter(i -> "MEASURED".equals(i.status()) && i.mileage() != null)
                    .toList();
            MileageDropDetector.DropAssessment drop = mileageDropDetector.assess(
                    measured,
                    pref.getMileageDropModeratePct(),
                    pref.getMileageDropSignificantPct(),
                    FormatUtil.mileageUnit(v.getFuelType()));

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("summary", summary);
            item.put("dropAssessment", drop);
            vehicleAnalytics.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("vehicles", vehicleAnalytics);
        result.put("moderateDropThresholdPct", pref.getMileageDropModeratePct());
        result.put("significantDropThresholdPct", pref.getMileageDropSignificantPct());
        return result;
    }
}

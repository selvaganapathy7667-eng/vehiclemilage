package com.rideiq.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.rideiq.analytics.EfficiencyScoreCalculator;
import com.rideiq.analytics.MileageCalculator;
import com.rideiq.dao.FuelRecordDao;
import com.rideiq.dao.MaintenanceDao;
import com.rideiq.dao.VehicleDao;
import com.rideiq.model.FuelRecord;
import com.rideiq.model.MaintenanceRecord;
import com.rideiq.model.Vehicle;

@Service
public class EfficiencyScoreService {

    private final VehicleDao vehicleDao;
    private final FuelRecordDao fuelRecordDao;
    private final MaintenanceDao maintenanceDao;
    private final MileageCalculator mileageCalculator;
    private final EfficiencyScoreCalculator scoreCalculator;

    public EfficiencyScoreService(
            VehicleDao vehicleDao,
            FuelRecordDao fuelRecordDao,
            MaintenanceDao maintenanceDao,
            MileageCalculator mileageCalculator,
            EfficiencyScoreCalculator scoreCalculator) {
        this.vehicleDao = vehicleDao;
        this.fuelRecordDao = fuelRecordDao;
        this.maintenanceDao = maintenanceDao;
        this.mileageCalculator = mileageCalculator;
        this.scoreCalculator = scoreCalculator;
    }

    public Map<String, Object> getEfficiencyScores(Long userId, Long vehicleId) {
        List<Vehicle> vehicles = vehicleDao.findByUserId(userId, null, null, null);
        if (vehicleId != null) {
            vehicles = vehicles.stream().filter(v -> v.getVehicleId().equals(vehicleId)).toList();
        }

        List<EfficiencyScoreCalculator.EfficiencyScoreResult> results = new ArrayList<>();
        for (Vehicle v : vehicles) {
            List<FuelRecord> fr = fuelRecordDao.findByVehicleChronological(v.getVehicleId(), userId);
            MileageCalculator.VehicleMileageSummary summary = mileageCalculator.summarizeVehicle(v, fr);
            List<MaintenanceRecord> maint = maintenanceDao.findByUserId(userId, v.getVehicleId());
            results.add(scoreCalculator.evaluate(v, summary, maint));
        }

        Double fleetAverage = results.stream()
                .filter(EfficiencyScoreCalculator.EfficiencyScoreResult::sufficientData)
                .mapToInt(EfficiencyScoreCalculator.EfficiencyScoreResult::overallScore)
                .average()
                .stream()
                .boxed()
                .findFirst()
                .orElse(null);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("fleetAverageScore", fleetAverage != null ? Math.round(fleetAverage) : null);
        out.put("vehicles", results);
        out.put("disclaimer", EfficiencyScoreCalculator.DISCLAIMER);
        return out;
    }
}

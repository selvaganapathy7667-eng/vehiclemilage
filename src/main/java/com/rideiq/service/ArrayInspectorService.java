package com.rideiq.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.rideiq.analytics.MileageCalculator;
import com.rideiq.datastructure.ArrayManager;
import com.rideiq.model.Distance;
import com.rideiq.model.IoTReading;
import com.rideiq.model.Mileage;
import com.rideiq.model.Refuel;
import com.rideiq.model.Vehicle;

/**
 * Exposes live user-scoped native array snapshots (Vehicle[], Refuel[], Distance[], Mileage[], IoTReading[])
 * for the Array Operations visualization page.
 */
@Service
public class ArrayInspectorService {

    private final VehicleService vehicleService;
    private final FuelRecordService fuelRecordService;
    private final IotService iotService;
    private final MileageCalculator mileageCalculator;

    public ArrayInspectorService(
            VehicleService vehicleService,
            FuelRecordService fuelRecordService,
            IotService iotService,
            MileageCalculator mileageCalculator) {
        this.vehicleService = vehicleService;
        this.fuelRecordService = fuelRecordService;
        this.iotService = iotService;
        this.mileageCalculator = mileageCalculator;
    }

    public Map<String, Object> getUserArraySnapshot(Long userId) {
        ArrayManager<Vehicle> vehicles = vehicleService.loadUserVehicleArray(userId);
        ArrayManager<Refuel> refuels = fuelRecordService.loadUserRefuelArray(userId, null);
        ArrayManager<Distance> distances = iotService.loadUserDistanceArray(userId);
        ArrayManager<IoTReading> readings = iotService.loadUserReadingArray(userId, null, true);

        ArrayManager<Mileage> mileages = new ArrayManager<>(new Mileage[1000]);
        for (int i = 0; i < vehicles.size(); i++) {
            Vehicle v = vehicles.get(i);
            ArrayManager<Refuel> vRefuels = fuelRecordService.loadUserRefuelArray(userId, v.getVehicleId());
            MileageCalculator.IntervalResult[] intervals = mileageCalculator.computeIntervalsArray(vRefuels);
            for (MileageCalculator.IntervalResult ir : intervals) {
                if ("MEASURED".equals(ir.status()) && ir.mileage() != null) {
                    Mileage m = new Mileage();
                    m.setMileageId(ir.recordId());
                    m.setVehicleId(v.getVehicleId());
                    m.setRecordDate(ir.refillDate());
                    m.setDistanceKm(ir.distanceTravelled());
                    m.setFuelConsumed(ir.fuelConsumed());
                    m.setMileageValue(ir.mileage());
                    m.setStatus(ir.status());
                    mileages.insert(m);
                }
            }
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("vehicles", describeArray("Vehicle[]", vehicles, v -> v.getVehicleName() + " (" + v.getRegistrationNumber() + ")"));
        out.put("refuels", describeArray("Refuel[]", refuels, r -> r.getRefillDate() + " · " + r.getFuelQuantity() + "u · ₹" + r.getTotalCost()));
        out.put("distances", describeArray("Distance[]", distances, d -> d.getDistanceTravelledKm() + " km (" + d.getInputSource() + ")"));
        out.put("mileages", describeArray("Mileage[]", mileages, m -> m.getRecordDate() + " · " + m.getMileageValue() + " km/u"));
        out.put("sensorReadings", describeArray("IoTReading[]", readings, r -> r.getDeviceId() + " · " + r.getSpeedKmph() + " km/h (" + r.getSource() + ")"));
        return out;
    }

    private <T> Map<String, Object> describeArray(
            String typeName,
            ArrayManager<T> manager,
            java.util.function.Function<T, String> labelFn) {
        int displaySlots = Math.min(manager.capacity(), Math.max(12, manager.size() + 4));
        List<Map<String, Object>> slots = new ArrayList<>();
        for (int i = 0; i < displaySlots; i++) {
            Map<String, Object> slot = new LinkedHashMap<>();
            slot.put("index", i);
            boolean occupied = i < manager.size();
            slot.put("occupied", occupied);
            slot.put("label", occupied ? labelFn.apply(manager.get(i)) : "null (empty)");
            slots.add(slot);
        }

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("arrayType", typeName);
        m.put("size", manager.size());
        m.put("capacity", manager.capacity());
        m.put("emptySlots", manager.emptySlots());
        m.put("utilizationPercent", Math.round(manager.utilizationPercent() * 100.0) / 100.0);
        m.put("slots", slots);
        return m;
    }
}

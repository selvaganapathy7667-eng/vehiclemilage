package com.rideiq.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.rideiq.analytics.MileageCalculator;
import com.rideiq.dao.FuelRecordDao;
import com.rideiq.dao.TripEstimateDao;
import com.rideiq.dao.VehicleDao;
import com.rideiq.dto.ToolsDTOs;
import com.rideiq.exception.ResourceNotFoundException;
import com.rideiq.model.FuelRecord;
import com.rideiq.model.TripEstimate;
import com.rideiq.model.Vehicle;
import com.rideiq.util.FormatUtil;
import com.rideiq.validation.InputSanitizer;

@Service
public class TripCalculatorService {

    private final TripEstimateDao tripDao;
    private final VehicleDao vehicleDao;
    private final FuelRecordDao fuelRecordDao;
    private final MileageCalculator mileageCalculator;

    public TripCalculatorService(
            TripEstimateDao tripDao,
            VehicleDao vehicleDao,
            FuelRecordDao fuelRecordDao,
            MileageCalculator mileageCalculator) {
        this.tripDao = tripDao;
        this.vehicleDao = vehicleDao;
        this.fuelRecordDao = fuelRecordDao;
        this.mileageCalculator = mileageCalculator;
    }

    @Transactional
    public ToolsDTOs.TripCalculationResponse calculate(Long userId, ToolsDTOs.TripCalculationRequest req) {
        Vehicle selected = vehicleDao.findByIdAndUserId(req.getVehicleId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Selected vehicle not found."));

        List<FuelRecord> records = fuelRecordDao.findByVehicleChronological(selected.getVehicleId(), userId);
        MileageCalculator.VehicleMileageSummary summary = mileageCalculator.summarizeVehicle(selected, records);

        BigDecimal mileageUsed;
        String mileageSource;
        if (req.getOverrideMileage() != null && req.getOverrideMileage().compareTo(BigDecimal.ZERO) > 0) {
            mileageUsed = req.getOverrideMileage().setScale(2, RoundingMode.HALF_UP);
            mileageSource = "MANUAL_OVERRIDE";
        } else if (summary.averageMileage() != null && summary.averageMileage().compareTo(BigDecimal.ZERO) > 0) {
            mileageUsed = summary.averageMileage();
            mileageSource = "HISTORICAL_AVERAGE";
        } else {
            mileageUsed = selected.getTargetMileage();
            mileageSource = "TARGET_MILEAGE";
        }

        BigDecimal totalDistance = req.isRoundTrip()
                ? req.getDistance().multiply(BigDecimal.valueOf(2))
                : req.getDistance();
        totalDistance = totalDistance.setScale(2, RoundingMode.HALF_UP);

        BigDecimal fuelRequired = totalDistance.divide(mileageUsed, 3, RoundingMode.HALF_UP);
        BigDecimal fuelCost = fuelRequired.multiply(req.getFuelPrice()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal toll = req.getTollCost() != null ? FormatUtil.scale2(req.getTollCost()) : BigDecimal.ZERO;
        BigDecimal parking = req.getParkingCost() != null ? FormatUtil.scale2(req.getParkingCost()) : BigDecimal.ZERO;
        BigDecimal totalCost = fuelCost.add(toll).add(parking).setScale(2, RoundingMode.HALF_UP);
        int passengers = Math.max(1, req.getPassengerCount());
        BigDecimal costPerPerson = totalCost.divide(BigDecimal.valueOf(passengers), 2, RoundingMode.HALF_UP);

        String tripName = req.getTripName() != null && !req.getTripName().isBlank()
                ? InputSanitizer.cleanAndCap(req.getTripName(), 120)
                : selected.getVehicleName() + " Trip (" + totalDistance + " km)";

        Long savedId = null;
        String createdAt = null;
        if (req.isSaveEstimate()) {
            TripEstimate entity = new TripEstimate();
            entity.setUserId(userId);
            entity.setVehicleId(selected.getVehicleId());
            entity.setTripName(tripName);
            entity.setDistance(FormatUtil.scale2(req.getDistance()));
            entity.setRoundTrip(req.isRoundTrip());
            entity.setTotalDistance(totalDistance);
            entity.setEstimatedMileage(mileageUsed);
            entity.setFuelPrice(FormatUtil.scale2(req.getFuelPrice()));
            entity.setFuelRequired(fuelRequired);
            entity.setTollCost(toll);
            entity.setParkingCost(parking);
            entity.setEstimatedCost(totalCost);
            entity.setPassengerCount(passengers);
            entity.setCostPerPerson(costPerPerson);
            TripEstimate created = tripDao.create(entity);
            savedId = created.getTripId();
            createdAt = created.getCreatedAt() != null ? created.getCreatedAt().toString() : null;
        }

        // Compare across all vehicles owned by the user
        List<ToolsDTOs.VehicleComparisonItem> comparisons = new ArrayList<>();
        for (Vehicle v : vehicleDao.findByUserId(userId, null, null, null)) {
            MileageCalculator.VehicleMileageSummary vs = mileageCalculator.summarizeVehicle(
                    v, fuelRecordDao.findByVehicleChronological(v.getVehicleId(), userId));
            BigDecimal m = vs.averageMileage() != null ? vs.averageMileage() : v.getTargetMileage();
            BigDecimal fq = totalDistance.divide(m, 3, RoundingMode.HALF_UP);
            BigDecimal fc = fq.multiply(req.getFuelPrice()).add(toll).add(parking).setScale(2, RoundingMode.HALF_UP);
            ToolsDTOs.VehicleComparisonItem item = new ToolsDTOs.VehicleComparisonItem();
            item.setVehicleId(v.getVehicleId());
            item.setVehicleName(v.getVehicleName());
            item.setFuelType(v.getFuelType());
            item.setMileageUsed(m);
            item.setFuelRequired(fq);
            item.setTotalTripCost(fc);
            comparisons.add(item);
        }

        ToolsDTOs.TripCalculationResponse res = new ToolsDTOs.TripCalculationResponse();
        res.setTripId(savedId);
        res.setVehicleId(selected.getVehicleId());
        res.setVehicleName(selected.getVehicleName());
        res.setFuelUnit(FormatUtil.fuelQuantityUnit(selected.getFuelType()));
        res.setMileageUnit(FormatUtil.mileageUnit(selected.getFuelType()));
        res.setTripName(tripName);
        res.setDistance(FormatUtil.scale2(req.getDistance()));
        res.setRoundTrip(req.isRoundTrip());
        res.setTotalDistance(totalDistance);
        res.setMileageUsed(mileageUsed);
        res.setMileageSource(mileageSource);
        res.setFuelPrice(FormatUtil.scale2(req.getFuelPrice()));
        res.setFuelRequired(fuelRequired);
        res.setFuelCost(fuelCost);
        res.setTollCost(toll);
        res.setParkingCost(parking);
        res.setTotalTripCost(totalCost);
        res.setPassengerCount(passengers);
        res.setCostPerPerson(costPerPerson);
        res.setVehicleComparisons(comparisons);
        res.setCreatedAt(createdAt);
        return res;
    }

    public List<TripEstimate> listHistory(Long userId) {
        return tripDao.findByUserId(userId);
    }

    @Transactional
    public void deleteTrip(Long userId, Long tripId) {
        if (tripDao.delete(tripId, userId) == 0) {
            throw new ResourceNotFoundException("Trip estimate not found.");
        }
    }
}

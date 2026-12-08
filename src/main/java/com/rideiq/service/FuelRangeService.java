package com.rideiq.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import org.springframework.stereotype.Service;

import com.rideiq.analytics.MileageCalculator;
import com.rideiq.dao.FuelRecordDao;
import com.rideiq.dao.UserPreferenceDao;
import com.rideiq.dao.VehicleDao;
import com.rideiq.dto.ToolsDTOs;
import com.rideiq.exception.BadRequestException;
import com.rideiq.exception.ResourceNotFoundException;
import com.rideiq.model.FuelRecord;
import com.rideiq.model.UserPreference;
import com.rideiq.model.Vehicle;
import com.rideiq.util.FormatUtil;

@Service
public class FuelRangeService {

    public static final String RANGE_DISCLAIMER =
            "Estimate only: calculated from your manually entered remaining fuel and historical measured mileage. RideIQ does not read live tank sensors.";

    private final VehicleDao vehicleDao;
    private final FuelRecordDao fuelRecordDao;
    private final UserPreferenceDao preferenceDao;
    private final MileageCalculator mileageCalculator;

    public FuelRangeService(
            VehicleDao vehicleDao,
            FuelRecordDao fuelRecordDao,
            UserPreferenceDao preferenceDao,
            MileageCalculator mileageCalculator) {
        this.vehicleDao = vehicleDao;
        this.fuelRecordDao = fuelRecordDao;
        this.preferenceDao = preferenceDao;
        this.mileageCalculator = mileageCalculator;
    }

    public ToolsDTOs.FuelRangeResponse estimate(Long userId, ToolsDTOs.FuelRangeRequest req) {
        Vehicle v = vehicleDao.findByIdAndUserId(req.getVehicleId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found."));

        if (v.getTankCapacity() != null && req.getRemainingFuel().compareTo(v.getTankCapacity()) > 0) {
            throw new BadRequestException("Remaining fuel cannot exceed vehicle tank capacity ("
                    + v.getTankCapacity() + " " + FormatUtil.fuelQuantityUnit(v.getFuelType()) + ").");
        }

        List<FuelRecord> records = fuelRecordDao.findByVehicleChronological(v.getVehicleId(), userId);
        MileageCalculator.VehicleMileageSummary summary = mileageCalculator.summarizeVehicle(v, records);

        BigDecimal mileageUsed;
        String source;
        if (req.getOverrideMileage() != null && req.getOverrideMileage().compareTo(BigDecimal.ZERO) > 0) {
            mileageUsed = req.getOverrideMileage().setScale(2, RoundingMode.HALF_UP);
            source = "MANUAL_OVERRIDE";
        } else if (summary.latestMileage() != null) {
            mileageUsed = summary.latestMileage();
            source = "RECENT_MEASURED_MILEAGE";
        } else if (summary.averageMileage() != null) {
            mileageUsed = summary.averageMileage();
            source = "HISTORICAL_AVERAGE";
        } else {
            mileageUsed = v.getTargetMileage();
            source = "TARGET_MILEAGE";
        }

        UserPreference pref = preferenceDao.getOrCreateDefault(userId);
        BigDecimal reserve = req.getReserveFuel() != null
                ? req.getReserveFuel()
                : (v.getReserveFuelLevel() != null ? v.getReserveFuelLevel() : pref.getReserveFuelDefault());

        BigDecimal remaining = FormatUtil.scale2(req.getRemainingFuel());
        BigDecimal usable = remaining.subtract(reserve).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalRange = remaining.multiply(mileageUsed).setScale(1, RoundingMode.HALF_UP);
        BigDecimal usableRange = usable.multiply(mileageUsed).setScale(1, RoundingMode.HALF_UP);
        BigDecimal pct = v.getTankCapacity() != null && v.getTankCapacity().compareTo(BigDecimal.ZERO) > 0
                ? remaining.multiply(BigDecimal.valueOf(100)).divide(v.getTankCapacity(), 1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        boolean lowWarning = remaining.compareTo(reserve) <= 0 || pct.compareTo(BigDecimal.valueOf(20)) <= 0;

        ToolsDTOs.FuelRangeResponse res = new ToolsDTOs.FuelRangeResponse();
        res.setVehicleId(v.getVehicleId());
        res.setVehicleName(v.getVehicleName());
        res.setFuelUnit(FormatUtil.fuelQuantityUnit(v.getFuelType()));
        res.setMileageUnit(FormatUtil.mileageUnit(v.getFuelType()));
        res.setTankCapacity(v.getTankCapacity());
        res.setRemainingFuel(remaining);
        res.setReserveFuel(FormatUtil.scale2(reserve));
        res.setUsableFuelAfterReserve(usable);
        res.setMileageUsed(mileageUsed);
        res.setMileageSource(source);
        res.setEstimatedTotalRangeKm(totalRange);
        res.setEstimatedUsableRangeKm(usableRange);
        res.setFuelPercentage(pct);
        res.setLowFuelWarning(lowWarning);
        res.setDisclaimer(RANGE_DISCLAIMER);
        return res;
    }
}

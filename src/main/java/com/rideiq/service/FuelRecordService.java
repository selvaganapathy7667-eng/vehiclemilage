package com.rideiq.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.rideiq.analytics.MileageCalculator;
import com.rideiq.analytics.MileageDropDetector;
import com.rideiq.dao.FuelRecordDao;
import com.rideiq.dao.ReceiptUploadDao;
import com.rideiq.dao.UserPreferenceDao;
import com.rideiq.dao.VehicleDao;
import com.rideiq.datastructure.ArrayManager;
import com.rideiq.dto.FuelDTOs;
import com.rideiq.exception.BadRequestException;
import com.rideiq.exception.ResourceNotFoundException;
import com.rideiq.model.FuelRecord;
import com.rideiq.model.Refuel;
import com.rideiq.model.UserPreference;
import com.rideiq.model.Vehicle;
import com.rideiq.util.FormatUtil;
import com.rideiq.validation.InputSanitizer;

@Service
public class FuelRecordService {

    private final FuelRecordDao fuelRecordDao;
    private final VehicleDao vehicleDao;
    private final ReceiptUploadDao receiptUploadDao;
    private final MileageCalculator mileageCalculator;
    private final MileageDropDetector mileageDropDetector;
    private final UserPreferenceDao preferenceDao;
    private final NotificationService notificationService;

    public FuelRecordService(
            FuelRecordDao fuelRecordDao,
            VehicleDao vehicleDao,
            ReceiptUploadDao receiptUploadDao,
            MileageCalculator mileageCalculator,
            MileageDropDetector mileageDropDetector,
            UserPreferenceDao preferenceDao,
            NotificationService notificationService) {
        this.fuelRecordDao = fuelRecordDao;
        this.vehicleDao = vehicleDao;
        this.receiptUploadDao = receiptUploadDao;
        this.mileageCalculator = mileageCalculator;
        this.mileageDropDetector = mileageDropDetector;
        this.preferenceDao = preferenceDao;
        this.notificationService = notificationService;
    }

    public FuelDTOs.PagedFuelResponse listRecords(
            Long userId,
            Long vehicleId,
            LocalDate fromDate,
            LocalDate toDate,
            String search,
            String sortBy,
            String sortDir,
            int page,
            int size) {

        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        int offset = safePage * safeSize;

        List<FuelRecord> records = fuelRecordDao.findFiltered(
                userId, vehicleId, fromDate, toDate, search, sortBy, sortDir, offset, safeSize);
        long total = fuelRecordDao.countFiltered(userId, vehicleId, fromDate, toDate, search);

        Map<Long, Vehicle> vehicleMap = new HashMap<>();
        Map<Long, Map<Long, MileageCalculator.IntervalResult>> intervalMaps = new HashMap<>();
        for (Vehicle v : vehicleDao.findByUserId(userId, null, null, null)) {
            vehicleMap.put(v.getVehicleId(), v);
            List<FuelRecord> allForVeh = fuelRecordDao.findByVehicleChronological(v.getVehicleId(), userId);
            Map<Long, MileageCalculator.IntervalResult> byRecordId = new HashMap<>();
            for (MileageCalculator.IntervalResult ir : mileageCalculator.computeIntervals(allForVeh)) {
                byRecordId.put(ir.recordId(), ir);
            }
            intervalMaps.put(v.getVehicleId(), byRecordId);
        }

        List<FuelDTOs.FuelRecordResponse> items = records.stream()
                .map(r -> toResponse(r, vehicleMap.get(r.getVehicleId()),
                        intervalMaps.getOrDefault(r.getVehicleId(), Map.of()).get(r.getRecordId())))
                .toList();

        FuelDTOs.PagedFuelResponse res = new FuelDTOs.PagedFuelResponse();
        res.setItems(items);
        res.setPage(safePage);
        res.setSize(safeSize);
        res.setTotalItems(total);
        res.setTotalPages((int) Math.ceil((double) total / safeSize));
        return res;
    }

    public List<FuelDTOs.FuelRecordResponse> listAllForExport(Long userId, Long vehicleId, LocalDate fromDate, LocalDate toDate) {
        return listRecords(userId, vehicleId, fromDate, toDate, null, "refill_date", "DESC", 0, 5000).getItems();
    }

    @Transactional
    public FuelDTOs.FuelRecordResponse createRecord(Long userId, FuelDTOs.FuelRecordRequest req) {
        Vehicle vehicle = vehicleDao.findByIdAndUserId(req.getVehicleId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Selected vehicle not found."));

        validateFuelPayload(vehicle, req, null, userId);

        FuelRecord rec = new FuelRecord();
        rec.setUserId(userId);
        applyRequest(rec, req);

        FuelRecord created = fuelRecordDao.create(rec);

        if (req.getReceiptId() != null) {
            receiptUploadDao.linkRecord(req.getReceiptId(), userId, created.getRecordId());
        }

        notificationService.notifyIfEnabled(
                userId,
                vehicle.getVehicleId(),
                "FUEL_SAVED",
                "Fuel Record Saved: " + vehicle.getVehicleName(),
                String.format("Logged %.2f %s for ₹%.2f on %s.",
                        created.getFuelQuantity(),
                        FormatUtil.fuelQuantityUnit(vehicle.getFuelType()),
                        created.getTotalCost(),
                        created.getRefillDate()),
                "fuel-saved-" + created.getRecordId());

        checkMileageDropAlert(userId, vehicle);

        return getRecord(userId, created.getRecordId());
    }

    @Transactional
    public FuelDTOs.FuelRecordResponse updateRecord(Long userId, Long recordId, FuelDTOs.FuelRecordRequest req) {
        FuelRecord existing = fuelRecordDao.findByIdAndUserId(recordId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Fuel record not found."));

        Vehicle vehicle = vehicleDao.findByIdAndUserId(req.getVehicleId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Selected vehicle not found."));

        validateFuelPayload(vehicle, req, recordId, userId);
        applyRequest(existing, req);
        fuelRecordDao.update(existing);

        return getRecord(userId, recordId);
    }

    @Transactional
    public void deleteRecord(Long userId, Long recordId) {
        int deleted = fuelRecordDao.delete(recordId, userId);
        if (deleted == 0) {
            throw new ResourceNotFoundException("Fuel record not found.");
        }
    }

    /**
     * Loads a user's refuel records (optionally filtered by vehicle) into a native Refuel[1000] array.
     */
    public ArrayManager<Refuel> loadUserRefuelArray(Long userId, Long vehicleId) {
        ArrayManager<Refuel> refuels = new ArrayManager<>(new Refuel[1000]);
        List<FuelRecord> rows = vehicleId != null
                ? fuelRecordDao.findByVehicleChronological(vehicleId, userId)
                : fuelRecordDao.findAllByUser(userId);
        for (FuelRecord f : rows) {
            refuels.insert(Refuel.fromFuelRecord(f));
        }
        return refuels;
    }

    public FuelDTOs.FuelRecordResponse getRecord(Long userId, Long recordId) {
        FuelRecord rec = fuelRecordDao.findByIdAndUserId(recordId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Fuel record not found."));
        Vehicle vehicle = vehicleDao.findByIdAndUserId(rec.getVehicleId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found."));
        ArrayManager<Refuel> refuels = loadUserRefuelArray(userId, vehicle.getVehicleId());
        MileageCalculator.IntervalResult[] intervals = mileageCalculator.computeIntervalsArray(refuels);
        MileageCalculator.IntervalResult matched = null;
        for (MileageCalculator.IntervalResult ir : intervals) {
            if (ir.recordId().equals(recordId)) {
                matched = ir;
                break;
            }
        }
        return toResponse(rec, vehicle, matched);
    }

    private void validateFuelPayload(Vehicle vehicle, FuelDTOs.FuelRecordRequest req, Long excludeRecordId, Long userId) {
        if (req.getFuelQuantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Fuel quantity must be greater than zero.");
        }
        if (req.getPricePerUnit().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Fuel price per unit must be greater than zero.");
        }
        if (vehicle.getTankCapacity() != null && req.getFuelQuantity().compareTo(vehicle.getTankCapacity().multiply(new BigDecimal("1.25"))) > 0) {
            throw new BadRequestException("Fuel quantity looks unusually larger than the vehicle's tank capacity ("
                    + vehicle.getTankCapacity() + " " + FormatUtil.fuelQuantityUnit(vehicle.getFuelType()) + ").");
        }
        if (req.getOdometerReading().compareTo(vehicle.getInitialOdometer()) < 0) {
            throw new BadRequestException("Odometer reading cannot be lower than the vehicle's initial odometer ("
                    + vehicle.getInitialOdometer() + " km).");
        }

        ArrayManager<Refuel> existing = loadUserRefuelArray(userId, vehicle.getVehicleId());
        for (int i = 0; i < existing.size(); i++) {
            Refuel other = existing.get(i);
            if (excludeRecordId != null && excludeRecordId.equals(other.getRefuelId())) {
                continue;
            }
            if (other.getRefillDate().isBefore(req.getRefillDate())
                    && req.getOdometerReading().compareTo(other.getOdometerReading()) < 0) {
                throw new BadRequestException("Odometer reading (" + req.getOdometerReading()
                        + " km) cannot be lower than an earlier refill on " + other.getRefillDate()
                        + " (" + other.getOdometerReading() + " km).");
            }
            if (other.getRefillDate().isAfter(req.getRefillDate())
                    && req.getOdometerReading().compareTo(other.getOdometerReading()) > 0) {
                throw new BadRequestException("Odometer reading (" + req.getOdometerReading()
                        + " km) cannot exceed a later refill on " + other.getRefillDate()
                        + " (" + other.getOdometerReading() + " km).");
            }
        }
    }

    private void applyRequest(FuelRecord rec, FuelDTOs.FuelRecordRequest req) {
        rec.setVehicleId(req.getVehicleId());
        rec.setRefillDate(req.getRefillDate());
        rec.setOdometerReading(FormatUtil.scale2(req.getOdometerReading()));
        rec.setFuelQuantity(FormatUtil.scale3(req.getFuelQuantity()));
        rec.setPricePerUnit(FormatUtil.scale2(req.getPricePerUnit()));
        BigDecimal computedTotal = req.getFuelQuantity().multiply(req.getPricePerUnit()).setScale(2, RoundingMode.HALF_UP);
        rec.setTotalCost(req.getTotalCost() != null && req.getTotalCost().compareTo(BigDecimal.ZERO) > 0
                ? FormatUtil.scale2(req.getTotalCost())
                : computedTotal);
        rec.setFullTank(req.isFullTank());
        rec.setFuelStation(InputSanitizer.cleanAndCap(req.getFuelStation(), 120));
        rec.setStationLocation(InputSanitizer.cleanAndCap(req.getStationLocation(), 120));
        rec.setNotes(InputSanitizer.cleanAndCap(req.getNotes(), 500));
    }

    private void checkMileageDropAlert(Long userId, Vehicle vehicle) {
        List<FuelRecord> records = fuelRecordDao.findByVehicleChronological(vehicle.getVehicleId(), userId);
        List<MileageCalculator.IntervalResult> measured = mileageCalculator.computeIntervals(records).stream()
                .filter(i -> "MEASURED".equals(i.status()) && i.mileage() != null)
                .toList();
        UserPreference pref = preferenceDao.getOrCreateDefault(userId);
        MileageDropDetector.DropAssessment assessment = mileageDropDetector.assess(
                measured,
                pref.getMileageDropModeratePct(),
                pref.getMileageDropSignificantPct(),
                FormatUtil.mileageUnit(vehicle.getFuelType()));

        if (assessment.sufficientData() && ("MODERATE_DROP".equals(assessment.severity())
                || "SIGNIFICANT_DROP".equals(assessment.severity()))) {
            Long latestRecId = measured.get(measured.size() - 1).recordId();
            notificationService.notifyIfEnabled(
                    userId,
                    vehicle.getVehicleId(),
                    "MILEAGE_DROP",
                    "Mileage Drop Alert: " + vehicle.getVehicleName(),
                    assessment.summary(),
                    "mileage-drop-" + vehicle.getVehicleId() + "-" + latestRecId);
        }
    }

    private FuelDTOs.FuelRecordResponse toResponse(FuelRecord r, Vehicle v, MileageCalculator.IntervalResult ir) {
        FuelDTOs.FuelRecordResponse dto = new FuelDTOs.FuelRecordResponse();
        dto.setRecordId(r.getRecordId());
        dto.setVehicleId(r.getVehicleId());
        dto.setVehicleName(v != null ? v.getVehicleName() : "Vehicle #" + r.getVehicleId());
        String fuelType = v != null ? v.getFuelType() : "PETROL";
        dto.setFuelType(fuelType);
        dto.setFuelUnit(FormatUtil.fuelQuantityUnit(fuelType));
        dto.setMileageUnit(FormatUtil.mileageUnit(fuelType));
        dto.setRefillDate(r.getRefillDate());
        dto.setOdometerReading(r.getOdometerReading());
        dto.setFuelQuantity(r.getFuelQuantity());
        dto.setPricePerUnit(r.getPricePerUnit());
        dto.setTotalCost(r.getTotalCost());
        dto.setFullTank(r.isFullTank());
        dto.setFuelStation(r.getFuelStation());
        dto.setStationLocation(r.getStationLocation());
        dto.setNotes(r.getNotes());
        if (ir != null) {
            dto.setCalculatedMileage(ir.mileage());
            dto.setIntervalDistance(ir.distanceTravelled());
            dto.setCostPerKm(ir.costPerKm());
            dto.setIntervalStatus(ir.status());
        }
        return dto;
    }
}

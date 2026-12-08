package com.rideiq.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.rideiq.analytics.EfficiencyScoreCalculator;
import com.rideiq.analytics.MileageCalculator;
import com.rideiq.dao.FuelRecordDao;
import com.rideiq.dao.MaintenanceDao;
import com.rideiq.dao.VehicleDao;
import com.rideiq.datastructure.ArrayManager;
import com.rideiq.dto.VehicleDTOs;
import com.rideiq.exception.BadRequestException;
import com.rideiq.exception.DuplicateResourceException;
import com.rideiq.exception.ResourceNotFoundException;
import com.rideiq.model.FuelRecord;
import com.rideiq.model.MaintenanceRecord;
import com.rideiq.model.Refuel;
import com.rideiq.model.Vehicle;
import com.rideiq.util.FormatUtil;
import com.rideiq.validation.InputSanitizer;

@Service
public class VehicleService {

    private static final Set<String> VALID_TYPES = Set.of("MOTORCYCLE", "SCOOTER", "CAR", "OTHER");
    private static final Set<String> VALID_FUELS = Set.of("PETROL", "DIESEL", "CNG");

    private final VehicleDao vehicleDao;
    private final FuelRecordDao fuelRecordDao;
    private final MaintenanceDao maintenanceDao;
    private final MileageCalculator mileageCalculator;
    private final EfficiencyScoreCalculator efficiencyCalculator;
    private final NotificationService notificationService;

    public VehicleService(
            VehicleDao vehicleDao,
            FuelRecordDao fuelRecordDao,
            MaintenanceDao maintenanceDao,
            MileageCalculator mileageCalculator,
            EfficiencyScoreCalculator efficiencyCalculator,
            NotificationService notificationService) {
        this.vehicleDao = vehicleDao;
        this.fuelRecordDao = fuelRecordDao;
        this.maintenanceDao = maintenanceDao;
        this.mileageCalculator = mileageCalculator;
        this.efficiencyCalculator = efficiencyCalculator;
        this.notificationService = notificationService;
    }

    /**
     * Loads user-scoped vehicles from JDBC into a native Vehicle[] array managed by ArrayManager.
     */
    public ArrayManager<Vehicle> loadUserVehicleArray(Long userId) {
        ArrayManager<Vehicle> manager = new ArrayManager<>(new Vehicle[100]);
        for (Vehicle v : vehicleDao.findByUserId(userId, null, null, null)) {
            manager.insert(v);
        }
        return manager;
    }

    public List<VehicleDTOs.VehicleCardResponse> listVehicles(Long userId, String search, String vehicleType, String fuelType) {
        ArrayManager<Vehicle> allVehicles = loadUserVehicleArray(userId);
        ArrayManager<Vehicle> filtered = new ArrayManager<>(new Vehicle[Math.max(16, allVehicles.size())]);

        String normSearch = search != null ? search.trim().toLowerCase() : "";
        String normType = vehicleType != null ? vehicleType.trim().toUpperCase() : "";
        String normFuel = fuelType != null ? fuelType.trim().toUpperCase() : "";

        allVehicles.traverse(v -> {
            boolean matchesSearch = normSearch.isEmpty()
                    || v.getVehicleName().toLowerCase().contains(normSearch)
                    || v.getBrand().toLowerCase().contains(normSearch)
                    || v.getModel().toLowerCase().contains(normSearch)
                    || v.getRegistrationNumber().toLowerCase().contains(normSearch);
            boolean matchesType = normType.isEmpty() || "ALL".equals(normType)
                    || normType.equalsIgnoreCase(v.getVehicleType());
            boolean matchesFuel = normFuel.isEmpty() || "ALL".equals(normFuel)
                    || normFuel.equalsIgnoreCase(v.getFuelType());
            if (matchesSearch && matchesType && matchesFuel) {
                filtered.insert(v);
            }
        });

        VehicleDTOs.VehicleCardResponse[] cards = new VehicleDTOs.VehicleCardResponse[filtered.size()];
        for (int i = 0; i < filtered.size(); i++) {
            cards[i] = buildVehicleCard(filtered.get(i), userId);
        }
        return Arrays.asList(cards);
    }

    public VehicleDTOs.VehicleCardResponse getVehicleCard(Long userId, Long vehicleId) {
        Vehicle v = requireOwnedVehicle(vehicleId, userId);
        return buildVehicleCard(v, userId);
    }

    public Vehicle requireOwnedVehicle(Long vehicleId, Long userId) {
        ArrayManager<Vehicle> vehicles = loadUserVehicleArray(userId);
        vehicles.selectionSort(Comparator.comparing(Vehicle::getVehicleId));
        Vehicle key = new Vehicle();
        key.setVehicleId(vehicleId);
        int idx = vehicles.binarySearch(key, Comparator.comparing(Vehicle::getVehicleId));
        if (idx < 0) {
            throw new ResourceNotFoundException("Vehicle not found.");
        }
        return vehicles.get(idx);
    }

    @Transactional
    public VehicleDTOs.VehicleCardResponse createVehicle(Long userId, VehicleDTOs.VehicleRequest req) {
        String type = normalizeVehicleType(req.getVehicleType());
        String fuel = normalizeFuelType(req.getFuelType());
        String reg = InputSanitizer.normalizeRegistrationNumber(req.getRegistrationNumber());

        ArrayManager<Vehicle> vehicles = loadUserVehicleArray(userId);
        Vehicle candidate = new Vehicle();
        candidate.setRegistrationNumber(reg);
        if (vehicles.containsDuplicate(candidate, (a, b) -> a.getRegistrationNumber().equalsIgnoreCase(b.getRegistrationNumber()))) {
            throw new DuplicateResourceException("A vehicle with registration number " + reg + " already exists.");
        }

        Vehicle v = new Vehicle();
        v.setUserId(userId);
        applyRequest(v, req, type, fuel, reg);
        Vehicle created = vehicleDao.create(v);
        vehicles.insert(created);

        notificationService.notifyIfEnabled(
                userId,
                created.getVehicleId(),
                "VEHICLE_ADDED",
                "Vehicle Registered: " + created.getVehicleName(),
                created.getBrand() + " " + created.getModel() + " (" + created.getRegistrationNumber() + ") added to your RideIQ garage.",
                "vehicle-added-" + created.getVehicleId());

        return buildVehicleCard(created, userId);
    }

    @Transactional
    public VehicleDTOs.VehicleCardResponse updateVehicle(Long userId, Long vehicleId, VehicleDTOs.VehicleRequest req) {
        ArrayManager<Vehicle> vehicles = loadUserVehicleArray(userId);
        int idx = vehicles.linearSearch(v -> v.getVehicleId().equals(vehicleId));
        if (idx < 0) {
            throw new ResourceNotFoundException("Vehicle not found.");
        }
        Vehicle existing = vehicles.get(idx);
        String type = normalizeVehicleType(req.getVehicleType());
        String fuel = normalizeFuelType(req.getFuelType());
        String reg = InputSanitizer.normalizeRegistrationNumber(req.getRegistrationNumber());

        int dupIdx = vehicles.linearSearch(v -> !v.getVehicleId().equals(vehicleId)
                && v.getRegistrationNumber().equalsIgnoreCase(reg));
        if (dupIdx >= 0) {
            throw new DuplicateResourceException("Another vehicle already uses registration number " + reg + ".");
        }

        applyRequest(existing, req, type, fuel, reg);
        vehicleDao.update(existing);
        vehicles.update(idx, existing);
        return buildVehicleCard(existing, userId);
    }

    @Transactional
    public void deleteVehicle(Long userId, Long vehicleId) {
        ArrayManager<Vehicle> vehicles = loadUserVehicleArray(userId);
        if (!vehicles.deleteFirstMatching(v -> v.getVehicleId().equals(vehicleId))) {
            throw new ResourceNotFoundException("Vehicle not found.");
        }
        int deleted = vehicleDao.delete(vehicleId, userId);
        if (deleted == 0) {
            throw new ResourceNotFoundException("Vehicle not found.");
        }
    }

    private VehicleDTOs.VehicleCardResponse buildVehicleCard(Vehicle v, Long userId) {
        ArrayManager<Refuel> refuels = new ArrayManager<>(new Refuel[1000]);
        for (FuelRecord fr : fuelRecordDao.findByVehicleChronological(v.getVehicleId(), userId)) {
            refuels.insert(Refuel.fromFuelRecord(fr));
        }
        MileageCalculator.VehicleMileageSummary summary = mileageCalculator.summarizeVehicleArray(v, refuels);
        List<MaintenanceRecord> maintRecords = maintenanceDao.findByUserId(userId, v.getVehicleId());
        EfficiencyScoreCalculator.EfficiencyScoreResult scoreRes = efficiencyCalculator.evaluate(v, summary, maintRecords);

        VehicleDTOs.VehicleCardResponse card = new VehicleDTOs.VehicleCardResponse();
        card.setVehicleId(v.getVehicleId());
        card.setVehicleName(v.getVehicleName());
        card.setBrand(v.getBrand());
        card.setModel(v.getModel());
        card.setRegistrationNumber(v.getRegistrationNumber());
        card.setVehicleType(v.getVehicleType());
        card.setFuelType(v.getFuelType());
        card.setFuelUnit(FormatUtil.fuelQuantityUnit(v.getFuelType()));
        card.setMileageUnit(FormatUtil.mileageUnit(v.getFuelType()));
        card.setManufacturingYear(v.getManufacturingYear());
        card.setPurchaseDate(v.getPurchaseDate());
        card.setInitialOdometer(v.getInitialOdometer());
        card.setLatestOdometer(summary.latestOdometer());
        card.setTankCapacity(v.getTankCapacity());
        card.setTargetMileage(v.getTargetMileage());
        card.setReserveFuelLevel(v.getReserveFuelLevel());
        card.setImagePath(v.getImagePath());
        card.setLatestMileage(summary.latestMileage());
        card.setAverageMileage(summary.averageMileage());
        card.setTotalFuelExpenses(summary.totalFuelCost());
        card.setTotalFuelConsumed(summary.totalFuelConsumed());
        card.setTotalDistanceTravelled(summary.totalMeasuredDistance());
        card.setRefillCount(refuels.size());

        // Estimated full-tank range using measured average (or target if no intervals yet)
        BigDecimal basisMileage = summary.averageMileage() != null ? summary.averageMileage() : v.getTargetMileage();
        if (basisMileage != null && v.getTankCapacity() != null) {
            card.setEstimatedRangeKm(v.getTankCapacity().multiply(basisMileage).setScale(1, RoundingMode.HALF_UP));
        }

        card.setMaintenanceStatus(resolveMaintenanceStatus(maintRecords, summary.latestOdometer()));
        card.setEfficiencyScore(scoreRes.overallScore());
        card.setEfficiencyClassification(scoreRes.classification());
        return card;
    }

    private String resolveMaintenanceStatus(List<MaintenanceRecord> records, BigDecimal currentOdo) {
        LocalDate today = LocalDate.now();
        boolean hasOverdue = records.stream()
                .filter(m -> !"COMPLETED".equalsIgnoreCase(m.getStatus()))
                .anyMatch(m -> (m.getNextServiceDate() != null && m.getNextServiceDate().isBefore(today))
                        || (m.getNextServiceOdometer() != null && currentOdo != null && currentOdo.compareTo(m.getNextServiceOdometer()) > 0));
        if (hasOverdue) return "OVERDUE";

        boolean hasDueSoon = records.stream()
                .filter(m -> !"COMPLETED".equalsIgnoreCase(m.getStatus()))
                .anyMatch(m -> (m.getNextServiceDate() != null && !m.getNextServiceDate().isAfter(today.plusDays(14)))
                        || (m.getNextServiceOdometer() != null && currentOdo != null
                            && m.getNextServiceOdometer().subtract(currentOdo).compareTo(new BigDecimal("400")) <= 0));
        if (hasDueSoon) return "DUE_SOON";
        return records.isEmpty() ? "NO_RECORDS" : "UP_TO_DATE";
    }

    private void applyRequest(Vehicle v, VehicleDTOs.VehicleRequest req, String type, String fuel, String reg) {
        v.setVehicleName(InputSanitizer.cleanAndCap(req.getVehicleName(), 100));
        v.setBrand(InputSanitizer.cleanAndCap(req.getBrand(), 80));
        v.setModel(InputSanitizer.cleanAndCap(req.getModel(), 80));
        v.setRegistrationNumber(reg);
        v.setVehicleType(type);
        v.setFuelType(fuel);
        v.setManufacturingYear(req.getManufacturingYear());
        v.setPurchaseDate(req.getPurchaseDate());
        v.setInitialOdometer(FormatUtil.scale2(req.getInitialOdometer()));
        v.setTankCapacity(FormatUtil.scale2(req.getTankCapacity()));
        v.setTargetMileage(FormatUtil.scale2(req.getTargetMileage()));
        v.setReserveFuelLevel(req.getReserveFuelLevel() != null
                ? FormatUtil.scale2(req.getReserveFuelLevel())
                : new BigDecimal("1.50"));
        v.setImagePath(InputSanitizer.cleanAndCap(req.getImagePath(), 255));
    }

    private String normalizeVehicleType(String type) {
        String norm = type == null ? "" : type.trim().toUpperCase();
        if (!VALID_TYPES.contains(norm)) {
            throw new BadRequestException("Vehicle type must be MOTORCYCLE, SCOOTER, CAR, or OTHER.");
        }
        return norm;
    }

    private String normalizeFuelType(String fuel) {
        String norm = fuel == null ? "" : fuel.trim().toUpperCase();
        if (!VALID_FUELS.contains(norm)) {
            throw new BadRequestException("Fuel type must be PETROL, DIESEL, or CNG.");
        }
        return norm;
    }
}

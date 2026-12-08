package com.rideiq.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.rideiq.dao.FuelRecordDao;
import com.rideiq.dao.MaintenanceDao;
import com.rideiq.dao.VehicleDao;
import com.rideiq.dto.ToolsDTOs;
import com.rideiq.exception.ResourceNotFoundException;
import com.rideiq.model.FuelRecord;
import com.rideiq.model.MaintenanceRecord;
import com.rideiq.model.MaintenanceSchedule;
import com.rideiq.model.Vehicle;
import com.rideiq.validation.InputSanitizer;

@Service
public class MaintenanceService {

    private final MaintenanceDao maintenanceDao;
    private final VehicleDao vehicleDao;
    private final FuelRecordDao fuelRecordDao;
    private final NotificationService notificationService;

    public MaintenanceService(
            MaintenanceDao maintenanceDao,
            VehicleDao vehicleDao,
            FuelRecordDao fuelRecordDao,
            NotificationService notificationService) {
        this.maintenanceDao = maintenanceDao;
        this.vehicleDao = vehicleDao;
        this.fuelRecordDao = fuelRecordDao;
        this.notificationService = notificationService;
    }

    public Map<String, Object> getMaintenanceOverview(Long userId, Long vehicleId) {
        List<Vehicle> vehicles = vehicleDao.findByUserId(userId, null, null, null);
        Map<Long, Vehicle> vehicleMap = new LinkedHashMap<>();
        Map<Long, BigDecimal> currentOdoMap = new LinkedHashMap<>();

        for (Vehicle v : vehicles) {
            vehicleMap.put(v.getVehicleId(), v);
            List<FuelRecord> fr = fuelRecordDao.findByVehicleChronological(v.getVehicleId(), userId);
            BigDecimal maxOdo = fr.isEmpty() ? v.getInitialOdometer()
                    : fr.stream().map(FuelRecord::getOdometerReading).max(BigDecimal::compareTo).orElse(v.getInitialOdometer());
            currentOdoMap.put(v.getVehicleId(), maxOdo);
        }

        List<MaintenanceRecord> records = maintenanceDao.findByUserId(userId, vehicleId);
        LocalDate today = LocalDate.now();

        List<Map<String, Object>> enriched = records.stream().map(m -> {
            Vehicle v = vehicleMap.get(m.getVehicleId());
            BigDecimal latestOdo = currentOdoMap.getOrDefault(m.getVehicleId(), BigDecimal.ZERO);
            String computedStatus = computeEffectiveStatus(m, today, latestOdo);

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("maintenanceId", m.getMaintenanceId());
            row.put("vehicleId", m.getVehicleId());
            row.put("vehicleName", v != null ? v.getVehicleName() : "Vehicle #" + m.getVehicleId());
            row.put("maintenanceType", m.getMaintenanceType());
            row.put("serviceDate", m.getServiceDate());
            row.put("serviceOdometer", m.getServiceOdometer());
            row.put("nextServiceDate", m.getNextServiceDate());
            row.put("nextServiceOdometer", m.getNextServiceOdometer());
            row.put("maintenanceCost", m.getMaintenanceCost());
            row.put("serviceCentre", m.getServiceCentre());
            row.put("status", computedStatus);
            row.put("notes", m.getNotes());
            row.put("completedAt", m.getCompletedAt());
            row.put("latestVehicleOdometer", latestOdo);
            return row;
        }).toList();

        BigDecimal totalCost = records.stream()
                .map(m -> m.getMaintenanceCost() != null ? m.getMaintenanceCost() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long overdueCount = enriched.stream().filter(r -> "OVERDUE".equals(r.get("status"))).count();
        long upcomingCount = enriched.stream().filter(r -> "UPCOMING".equals(r.get("status"))).count();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("records", enriched);
        out.put("schedules", maintenanceDao.findSchedulesByUser(userId, vehicleId));
        out.put("totalMaintenanceCost", totalCost);
        out.put("overdueCount", overdueCount);
        out.put("upcomingCount", upcomingCount);
        return out;
    }

    @Transactional
    public MaintenanceRecord create(Long userId, ToolsDTOs.MaintenanceRequest req) {
        Vehicle v = vehicleDao.findByIdAndUserId(req.getVehicleId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found."));

        MaintenanceRecord m = new MaintenanceRecord();
        m.setUserId(userId);
        applyRequest(m, req, userId);

        // Auto-compute next service date/odometer from user-configured schedule if omitted
        Optional<MaintenanceSchedule> sched = maintenanceDao.findSchedule(v.getVehicleId(), userId, m.getMaintenanceType());
        if (sched.isPresent() && sched.get().isEnabled()) {
            if (m.getNextServiceDate() == null && sched.get().getIntervalDays() != null) {
                m.setNextServiceDate(m.getServiceDate().plusDays(sched.get().getIntervalDays()));
            }
            if (m.getNextServiceOdometer() == null && m.getServiceOdometer() != null && sched.get().getIntervalKm() != null) {
                m.setNextServiceOdometer(m.getServiceOdometer().add(sched.get().getIntervalKm()));
            }
        }

        if ("COMPLETED".equalsIgnoreCase(m.getStatus())) {
            m.setCompletedAt(Instant.now());
        }
        return maintenanceDao.create(m);
    }

    @Transactional
    public MaintenanceRecord update(Long userId, Long maintenanceId, ToolsDTOs.MaintenanceRequest req) {
        MaintenanceRecord existing = maintenanceDao.findByIdAndUserId(maintenanceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Maintenance record not found."));
        vehicleDao.findByIdAndUserId(req.getVehicleId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found."));

        applyRequest(existing, req, userId);
        if ("COMPLETED".equalsIgnoreCase(existing.getStatus()) && existing.getCompletedAt() == null) {
            existing.setCompletedAt(Instant.now());
        }
        maintenanceDao.update(existing);
        return existing;
    }

    @Transactional
    public MaintenanceRecord markCompleted(Long userId, Long maintenanceId) {
        MaintenanceRecord existing = maintenanceDao.findByIdAndUserId(maintenanceId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Maintenance record not found."));
        existing.setStatus("COMPLETED");
        existing.setCompletedAt(Instant.now());
        maintenanceDao.update(existing);

        Vehicle v = vehicleDao.findByIdAndUserId(existing.getVehicleId(), userId).orElse(null);
        String vName = v != null ? v.getVehicleName() : "your vehicle";
        notificationService.notifyIfEnabled(
                userId,
                existing.getVehicleId(),
                "MAINTENANCE_COMPLETED",
                "Maintenance Completed: " + existing.getMaintenanceType(),
                existing.getMaintenanceType() + " marked completed for " + vName + ".",
                "maint-done-" + existing.getMaintenanceId());

        // Automatically schedule next reminder if user configured a custom interval
        maintenanceDao.findSchedule(existing.getVehicleId(), userId, existing.getMaintenanceType())
                .filter(MaintenanceSchedule::isEnabled)
                .ifPresent(sched -> {
                    MaintenanceRecord next = new MaintenanceRecord();
                    next.setUserId(userId);
                    next.setVehicleId(existing.getVehicleId());
                    next.setMaintenanceType(existing.getMaintenanceType());
                    LocalDate baseDate = LocalDate.now();
                    next.setServiceDate(baseDate);
                    next.setServiceOdometer(existing.getServiceOdometer());
                    if (sched.getIntervalDays() != null) {
                        next.setNextServiceDate(baseDate.plusDays(sched.getIntervalDays()));
                    }
                    if (existing.getServiceOdometer() != null && sched.getIntervalKm() != null) {
                        next.setNextServiceOdometer(existing.getServiceOdometer().add(sched.getIntervalKm()));
                    }
                    next.setMaintenanceCost(BigDecimal.ZERO);
                    next.setServiceCentre(existing.getServiceCentre());
                    next.setStatus("UPCOMING");
                    next.setNotes("Auto-scheduled from configured vehicle service interval.");
                    maintenanceDao.create(next);
                });

        return existing;
    }

    @Transactional
    public void delete(Long userId, Long maintenanceId) {
        if (maintenanceDao.delete(maintenanceId, userId) == 0) {
            throw new ResourceNotFoundException("Maintenance record not found.");
        }
    }

    @Transactional
    public MaintenanceSchedule saveSchedule(Long userId, ToolsDTOs.MaintenanceScheduleRequest req) {
        vehicleDao.findByIdAndUserId(req.getVehicleId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found."));
        MaintenanceSchedule s = new MaintenanceSchedule();
        s.setVehicleId(req.getVehicleId());
        s.setUserId(userId);
        s.setMaintenanceType(InputSanitizer.cleanAndCap(req.getMaintenanceType(), 60));
        s.setIntervalDays(req.getIntervalDays());
        s.setIntervalKm(req.getIntervalKm());
        s.setReminderDaysBefore(req.getReminderDaysBefore() != null ? req.getReminderDaysBefore() : 7);
        s.setReminderKmBefore(req.getReminderKmBefore() != null ? req.getReminderKmBefore() : new BigDecimal("300.00"));
        s.setEnabled(req.isEnabled());
        return maintenanceDao.upsertSchedule(s);
    }

    @Transactional
    public void deleteSchedule(Long userId, Long scheduleId) {
        if (maintenanceDao.deleteSchedule(scheduleId, userId) == 0) {
            throw new ResourceNotFoundException("Service interval schedule not found.");
        }
    }

    public void evaluateRemindersForUser(Long userId) {
        Map<String, Object> overview = getMaintenanceOverview(userId, null);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> records = (List<Map<String, Object>>) overview.get("records");
        LocalDate today = LocalDate.now();
        for (Map<String, Object> row : records) {
            String status = (String) row.get("status");
            Long maintId = (Long) row.get("maintenanceId");
            Long vehId = (Long) row.get("vehicleId");
            String vName = (String) row.get("vehicleName");
            String type = (String) row.get("maintenanceType");
            LocalDate nextDate = (LocalDate) row.get("nextServiceDate");

            if ("OVERDUE".equals(status)) {
                String nType = resolveReminderType(type, true);
                notificationService.notifyIfEnabled(
                        userId, vehId, nType,
                        "Overdue: " + type + " (" + vName + ")",
                        type + " for " + vName + " is overdue. Please inspect and update once completed.",
                        "maint-overdue-" + maintId + "-" + today);
            } else if ("UPCOMING".equals(status) && nextDate != null && !nextDate.isAfter(today.plusDays(7))) {
                String nType = resolveReminderType(type, false);
                notificationService.notifyIfEnabled(
                        userId, vehId, nType,
                        "Upcoming: " + type + " (" + vName + ")",
                        type + " for " + vName + " is scheduled by " + nextDate + ".",
                        "maint-upcoming-" + maintId + "-" + nextDate);
            }
        }
    }

    private String resolveReminderType(String maintenanceType, boolean overdue) {
        String upper = maintenanceType != null ? maintenanceType.toUpperCase() : "";
        if (upper.contains("INSURANCE")) return "INSURANCE_EXPIRY";
        if (upper.contains("PUC") || upper.contains("POLLUTION")) return "PUC_EXPIRY";
        return overdue ? "MAINTENANCE_OVERDUE" : "MAINTENANCE_UPCOMING";
    }

    private String computeEffectiveStatus(MaintenanceRecord m, LocalDate today, BigDecimal latestOdo) {
        if ("COMPLETED".equalsIgnoreCase(m.getStatus())) {
            return "COMPLETED";
        }
        if ((m.getNextServiceDate() != null && m.getNextServiceDate().isBefore(today))
                || (m.getNextServiceOdometer() != null && latestOdo != null
                    && latestOdo.compareTo(m.getNextServiceOdometer()) > 0)) {
            return "OVERDUE";
        }
        return "UPCOMING";
    }

    private void applyRequest(MaintenanceRecord m, ToolsDTOs.MaintenanceRequest req, Long userId) {
        m.setVehicleId(req.getVehicleId());
        m.setUserId(userId);
        m.setMaintenanceType(InputSanitizer.cleanAndCap(req.getMaintenanceType(), 60));
        m.setServiceDate(req.getServiceDate());
        m.setServiceOdometer(req.getServiceOdometer());
        m.setNextServiceDate(req.getNextServiceDate());
        m.setNextServiceOdometer(req.getNextServiceOdometer());
        m.setMaintenanceCost(req.getMaintenanceCost() != null ? req.getMaintenanceCost() : BigDecimal.ZERO);
        m.setServiceCentre(InputSanitizer.cleanAndCap(req.getServiceCentre(), 120));
        m.setStatus("COMPLETED".equalsIgnoreCase(req.getStatus()) ? "COMPLETED" : "UPCOMING");
        m.setNotes(InputSanitizer.cleanAndCap(req.getNotes(), 500));
    }
}

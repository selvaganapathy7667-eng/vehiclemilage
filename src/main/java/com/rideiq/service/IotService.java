package com.rideiq.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.rideiq.dao.DistanceDao;
import com.rideiq.dao.IotDeviceDao;
import com.rideiq.dao.IotReadingDao;
import com.rideiq.dao.VehicleDao;
import com.rideiq.datastructure.ArrayManager;
import com.rideiq.dto.IotDTOs;
import com.rideiq.exception.BadRequestException;
import com.rideiq.exception.DuplicateResourceException;
import com.rideiq.exception.ResourceNotFoundException;
import com.rideiq.model.Distance;
import com.rideiq.model.IoTReading;
import com.rideiq.model.IotDevice;
import com.rideiq.model.Vehicle;
import com.rideiq.validation.InputSanitizer;

/**
 * Array-backed IoT Telemetry & Simulation Service.
 * Processes interval readings into IoTReading[] and Distance[] arrays before JDBC persistence.
 */
@Service
public class IotService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final long ONLINE_WINDOW_SECONDS = 20L;

    private final IotDeviceDao deviceDao;
    private final IotReadingDao readingDao;
    private final DistanceDao distanceDao;
    private final VehicleDao vehicleDao;
    private final PasswordEncoder passwordEncoder;

    public IotService(
            IotDeviceDao deviceDao,
            IotReadingDao readingDao,
            DistanceDao distanceDao,
            VehicleDao vehicleDao,
            PasswordEncoder passwordEncoder) {
        this.deviceDao = deviceDao;
        this.readingDao = readingDao;
        this.distanceDao = distanceDao;
        this.vehicleDao = vehicleDao;
        this.passwordEncoder = passwordEncoder;
    }

    public ArrayManager<IoTReading> loadUserReadingArray(Long userId, Long vehicleId, boolean includeSimulated) {
        ArrayManager<IoTReading> sensorReadings = new ArrayManager<>(new IoTReading[1000]);
        for (IoTReading r : readingDao.findByUser(userId, vehicleId, includeSimulated, 1000)) {
            sensorReadings.insert(r);
        }
        return sensorReadings;
    }

    public ArrayManager<Distance> loadUserDistanceArray(Long userId) {
        ArrayManager<Distance> distances = new ArrayManager<>(new Distance[1000]);
        for (Distance d : distanceDao.findByUserId(userId, 1000)) {
            distances.insert(d);
        }
        return distances;
    }

    @Transactional
    public Map<String, Object> registerDevice(Long userId, IotDTOs.RegisterDeviceRequest req) {
        Vehicle v = vehicleDao.findByIdAndUserId(req.getVehicleId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Selected vehicle not found."));

        String deviceId = (req.getDeviceId() != null && !req.getDeviceId().isBlank())
                ? InputSanitizer.cleanAndCap(req.getDeviceId().trim().toUpperCase(), 80)
                : generateDeviceId();

        if (deviceDao.findByDeviceId(deviceId).isPresent()) {
            throw new DuplicateResourceException("Device ID " + deviceId + " is already registered.");
        }

        byte[] rawBytes = new byte[24];
        SECURE_RANDOM.nextBytes(rawBytes);
        String rawSecret = "riq_" + HexFormat.of().formatHex(rawBytes);

        IotDevice device = new IotDevice();
        device.setDeviceId(deviceId);
        device.setUserId(userId);
        device.setVehicleId(v.getVehicleId());
        device.setDeviceName(InputSanitizer.cleanAndCap(req.getDeviceName(), 100));
        device.setDeviceSecretHash(passwordEncoder.encode(rawSecret));
        device.setWheelCircumferenceM(req.getWheelCircumferenceM() != null ? req.getWheelCircumferenceM() : new BigDecimal("1.850"));
        device.setFlowCalibrationFactor(req.getFlowCalibrationFactor() != null ? req.getFlowCalibrationFactor() : new BigDecimal("450.000"));
        device.setActive(true);

        IotDevice created = deviceDao.create(device);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("deviceId", created.getDeviceId());
        out.put("deviceName", created.getDeviceName());
        out.put("vehicleId", created.getVehicleId());
        out.put("vehicleName", v.getVehicleName());
        out.put("wheelCircumferenceM", created.getWheelCircumferenceM());
        out.put("flowCalibrationFactor", created.getFlowCalibrationFactor());
        out.put("deviceSecret", rawSecret); // Shown once to flash into config.h
        return out;
    }

    @Transactional
    public Map<String, Object> ingestDeviceReading(
            String headerDeviceId,
            String headerDeviceKey,
            IotDTOs.SensorReadingRequest req) {

        if (headerDeviceId == null || headerDeviceId.isBlank() || headerDeviceKey == null || headerDeviceKey.isBlank()) {
            throw new BadCredentialsException("Missing X-Device-Id or X-Device-Key authentication headers.");
        }
        if (!headerDeviceId.trim().equalsIgnoreCase(req.getDeviceId().trim())) {
            throw new BadCredentialsException("Header device ID does not match payload deviceId.");
        }

        IotDevice device = deviceDao.findByDeviceId(headerDeviceId.trim())
                .orElseThrow(() -> new BadCredentialsException("Unknown IoT device."));

        if (!device.isActive()) {
            throw new BadRequestException("IoT device is deactivated.");
        }
        if (!passwordEncoder.matches(headerDeviceKey.trim(), device.getDeviceSecretHash())) {
            throw new BadCredentialsException("Invalid IoT device secret.");
        }
        if (!device.getVehicleId().equals(req.getVehicleId())) {
            throw new BadRequestException("Device is paired to a different vehicle.");
        }

        // Timestamp sanity check (reject readings > 10 minutes in the future)
        Instant now = Instant.now();
        Instant ts = req.getReadingTimestamp() != null ? req.getReadingTimestamp() : now;
        if (ts.isAfter(now.plusSeconds(600))) {
            throw new BadRequestException("Reading timestamp cannot be in the future.");
        }

        // Prevent duplicate reading ingestion (handles retries / device restarts cleanly)
        if (readingDao.existsByDeviceAndReadingId(device.getDeviceId(), req.getReadingId().trim())) {
            Map<String, Object> dup = new LinkedHashMap<>();
            dup.put("duplicate", true);
            dup.put("readingId", req.getReadingId());
            dup.put("message", "Duplicate reading ignored safely.");
            return dup;
        }

        BigDecimal computedDistKm = req.getDistanceKm() != null
                ? req.getDistanceKm().setScale(4, RoundingMode.HALF_UP)
                : Distance.computeFromWheelRotations(req.getWheelRotations(), device.getWheelCircumferenceM());

        BigDecimal fuelConsumed = req.getFuelConsumedLitres().setScale(4, RoundingMode.HALF_UP);
        BigDecimal intervalMileage = fuelConsumed.compareTo(BigDecimal.ZERO) > 0
                ? computedDistKm.divide(fuelConsumed, 2, RoundingMode.HALF_UP)
                : null;

        // Flow rate in L/hour for a 5-second interval if not provided by firmware
        BigDecimal flowRateLph = req.getFlowRateLph() != null
                ? req.getFlowRateLph().setScale(3, RoundingMode.HALF_UP)
                : fuelConsumed.multiply(BigDecimal.valueOf(720)).setScale(3, RoundingMode.HALF_UP);

        // Load user array before processing & persist via JDBC
        ArrayManager<IoTReading> readingsArr = loadUserReadingArray(device.getUserId(), device.getVehicleId(), false);
        ArrayManager<Distance> distancesArr = loadUserDistanceArray(device.getUserId());

        Distance dist = new Distance();
        dist.setVehicleId(device.getVehicleId());
        dist.setUserId(device.getUserId());
        dist.setWheelRotations(req.getWheelRotations());
        dist.setWheelCircumferenceM(device.getWheelCircumferenceM());
        dist.setDistanceTravelledKm(computedDistKm);
        dist.setRecordedAt(ts);
        dist.setInputSource("IOT");
        Distance savedDist = distanceDao.create(dist);
        distancesArr.insert(savedDist);

        IoTReading reading = new IoTReading();
        reading.setDeviceId(device.getDeviceId());
        reading.setReadingId(InputSanitizer.cleanAndCap(req.getReadingId(), 120));
        reading.setVehicleId(device.getVehicleId());
        reading.setUserId(device.getUserId());
        reading.setWheelRotations(req.getWheelRotations());
        reading.setDistanceKm(computedDistKm);
        reading.setFuelConsumedLitres(fuelConsumed);
        reading.setSpeedKmph(req.getSpeedKmph().setScale(2, RoundingMode.HALF_UP));
        reading.setFuelLevelPercent(req.getFuelLevelPercent());
        reading.setFlowRateLph(flowRateLph);
        reading.setCalculatedMileageKmpl(intervalMileage);
        reading.setSource("IOT");
        reading.setSimulated(false);
        reading.setReadingTimestamp(ts);

        IoTReading savedReading = readingDao.create(reading);
        readingsArr.insert(savedReading);
        deviceDao.updateLastSeen(device.getDeviceId(), now, req.getRssi());

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("duplicate", false);
        out.put("reading", savedReading);
        out.put("distanceRecord", savedDist);
        out.put("arrayCount", readingsArr.size());
        return out;
    }

    @Transactional
    public Map<String, Object> recordSimulatedReading(Long userId, IotDTOs.SimulateRequest req) {
        Vehicle v = vehicleDao.findByIdAndUserId(req.getVehicleId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found."));

        BigDecimal circumference = new BigDecimal("1.850");
        BigDecimal distKm = Distance.computeFromWheelRotations(req.getWheelRotations(), circumference);
        BigDecimal fuel = req.getFuelConsumedLitres().setScale(4, RoundingMode.HALF_UP);
        BigDecimal mileage = fuel.compareTo(BigDecimal.ZERO) > 0
                ? distKm.divide(fuel, 2, RoundingMode.HALF_UP)
                : null;
        BigDecimal flowRateLph = fuel.multiply(BigDecimal.valueOf(720)).setScale(3, RoundingMode.HALF_UP);

        ArrayManager<IoTReading> readingsArr = loadUserReadingArray(userId, v.getVehicleId(), true);

        Distance dist = new Distance();
        dist.setVehicleId(v.getVehicleId());
        dist.setUserId(userId);
        dist.setWheelRotations(req.getWheelRotations());
        dist.setWheelCircumferenceM(circumference);
        dist.setDistanceTravelledKm(distKm);
        dist.setRecordedAt(Instant.now());
        dist.setInputSource("SIMULATED");
        distanceDao.create(dist);

        IoTReading sim = new IoTReading();
        sim.setDeviceId("SIM-" + v.getVehicleId());
        sim.setReadingId("sim-" + System.nanoTime());
        sim.setVehicleId(v.getVehicleId());
        sim.setUserId(userId);
        sim.setWheelRotations(req.getWheelRotations());
        sim.setDistanceKm(distKm);
        sim.setFuelConsumedLitres(fuel);
        sim.setSpeedKmph(req.getSpeedKmph().setScale(2, RoundingMode.HALF_UP));
        sim.setFuelLevelPercent(req.getFuelLevelPercent());
        sim.setFlowRateLph(flowRateLph);
        sim.setCalculatedMileageKmpl(mileage);
        sim.setSource("SIMULATED");
        sim.setSimulated(true);
        sim.setReadingTimestamp(Instant.now());

        IoTReading saved = readingDao.create(sim);
        readingsArr.insert(saved);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("reading", saved);
        out.put("simulated", true);
        out.put("label", "SIMULATED");
        return out;
    }

    @Transactional
    public int resetSimulation(Long userId) {
        return readingDao.deleteSimulatedByUser(userId);
    }

    public Map<String, Object> getLatestTelemetry(Long userId, Long vehicleId, boolean includeSimulated) {
        ArrayManager<IoTReading> readings = loadUserReadingArray(userId, vehicleId, includeSimulated);
        IoTReading latest = readings.isEmpty() ? null : readings.get(0);

        double totalDistKm = readings.sum(r -> r.getDistanceKm() != null ? r.getDistanceKm().doubleValue() : 0.0);
        double totalFuelL = readings.sum(r -> r.getFuelConsumedLitres() != null ? r.getFuelConsumedLitres().doubleValue() : 0.0);
        long totalRotations = 0L;
        for (int i = 0; i < readings.size(); i++) {
            totalRotations += readings.get(i).getWheelRotations();
        }
        BigDecimal avgMileage = totalFuelL > 0
                ? BigDecimal.valueOf(totalDistKm / totalFuelL).setScale(2, RoundingMode.HALF_UP)
                : null;

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("latest", latest);
        out.put("totalReadings", readings.size());
        out.put("totalWheelRotations", totalRotations);
        out.put("totalDistanceKm", BigDecimal.valueOf(totalDistKm).setScale(3, RoundingMode.HALF_UP));
        out.put("totalFuelConsumedLitres", BigDecimal.valueOf(totalFuelL).setScale(4, RoundingMode.HALF_UP));
        out.put("averageMileageKmpl", avgMileage);
        out.put("prototypeNote", "IoT flow telemetry uses a safe water-based YF-S201 prototype sensor; readings are interval-based (not purchase expenses).");
        return out;
    }

    public List<IoTReading> getHistory(Long userId, Long vehicleId, boolean includeSimulated) {
        ArrayManager<IoTReading> readings = loadUserReadingArray(userId, vehicleId, includeSimulated);
        return Arrays.asList(readings.toExactArray(IoTReading[]::new));
    }

    public List<Map<String, Object>> getDeviceStatus(Long userId) {
        Instant now = Instant.now();
        List<IotDevice> devices = deviceDao.findByUserId(userId);
        return devices.stream().map(d -> {
            boolean online = d.isActive() && d.getLastSeenAt() != null
                    && Duration.between(d.getLastSeenAt(), now).getSeconds() <= ONLINE_WINDOW_SECONDS;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("deviceId", d.getDeviceId());
            m.put("deviceName", d.getDeviceName());
            m.put("vehicleId", d.getVehicleId());
            m.put("active", d.isActive());
            m.put("online", online);
            m.put("status", online ? "ONLINE" : "OFFLINE");
            m.put("lastSeenAt", d.getLastSeenAt());
            m.put("lastRssi", d.getLastRssi());
            m.put("wheelCircumferenceM", d.getWheelCircumferenceM());
            m.put("flowCalibrationFactor", d.getFlowCalibrationFactor());
            return m;
        }).toList();
    }

    private String generateDeviceId() {
        byte[] b = new byte[3];
        SECURE_RANDOM.nextBytes(b);
        return "RIDEIQ-ESP32-" + HexFormat.of().formatHex(b).toUpperCase();
    }
}

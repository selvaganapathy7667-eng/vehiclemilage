package com.rideiq.dao;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import com.rideiq.model.IotDevice;

@Repository
public class IotDeviceDao {

    private final JdbcTemplate jdbcTemplate;

    private static final RowMapper<IotDevice> ROW_MAPPER = (rs, rowNum) -> {
        IotDevice d = new IotDevice();
        d.setId(rs.getLong("id"));
        d.setDeviceId(rs.getString("device_id"));
        d.setUserId(rs.getLong("user_id"));
        d.setVehicleId(rs.getLong("vehicle_id"));
        d.setDeviceName(rs.getString("device_name"));
        d.setDeviceSecretHash(rs.getString("device_secret_hash"));
        d.setWheelCircumferenceM(rs.getBigDecimal("wheel_circumference_m"));
        d.setFlowCalibrationFactor(rs.getBigDecimal("flow_calibration_factor"));
        d.setActive(rs.getBoolean("active"));
        Timestamp lastSeen = rs.getTimestamp("last_seen_at");
        d.setLastSeenAt(lastSeen != null ? lastSeen.toInstant() : null);
        int rssi = rs.getInt("last_rssi");
        d.setLastRssi(rs.wasNull() ? null : rssi);
        Timestamp created = rs.getTimestamp("created_at");
        d.setCreatedAt(created != null ? created.toInstant() : null);
        return d;
    };

    public IotDeviceDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<IotDevice> findByDeviceId(String deviceId) {
        return jdbcTemplate.query(
                "SELECT id, device_id, user_id, vehicle_id, device_name, device_secret_hash, wheel_circumference_m, flow_calibration_factor, active, last_seen_at, last_rssi, created_at FROM iot_devices WHERE device_id = ?",
                ROW_MAPPER, deviceId).stream().findFirst();
    }

    public List<IotDevice> findByUserId(Long userId) {
        return jdbcTemplate.query(
                "SELECT id, device_id, user_id, vehicle_id, device_name, device_secret_hash, wheel_circumference_m, flow_calibration_factor, active, last_seen_at, last_rssi, created_at FROM iot_devices WHERE user_id = ? ORDER BY created_at DESC",
                ROW_MAPPER, userId);
    }

    public IotDevice create(IotDevice d) {
        String sql = """
                INSERT INTO iot_devices
                (device_id, user_id, vehicle_id, device_name, device_secret_hash, wheel_circumference_m, flow_calibration_factor, active, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        KeyHolder kh = new GeneratedKeyHolder();
        Instant now = Instant.now();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, d.getDeviceId());
            ps.setLong(2, d.getUserId());
            ps.setLong(3, d.getVehicleId());
            ps.setString(4, d.getDeviceName());
            ps.setString(5, d.getDeviceSecretHash());
            ps.setBigDecimal(6, d.getWheelCircumferenceM());
            ps.setBigDecimal(7, d.getFlowCalibrationFactor());
            ps.setBoolean(8, d.isActive());
            ps.setTimestamp(9, Timestamp.from(now));
            return ps;
        }, kh);
        Long id = JdbcKeyHelper.extractId(kh, "id");
        if (id != null) d.setId(id);
        d.setCreatedAt(now);
        return d;
    }

    public void updateLastSeen(String deviceId, Instant seenAt, Integer rssi) {
        jdbcTemplate.update(
                "UPDATE iot_devices SET last_seen_at = ?, last_rssi = ? WHERE device_id = ?",
                Timestamp.from(seenAt), rssi, deviceId);
    }
}

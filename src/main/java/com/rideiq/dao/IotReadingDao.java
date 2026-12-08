package com.rideiq.dao;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import com.rideiq.model.IoTReading;

@Repository
public class IotReadingDao {

    private final JdbcTemplate jdbcTemplate;

    private static final RowMapper<IoTReading> ROW_MAPPER = (rs, rowNum) -> {
        IoTReading r = new IoTReading();
        r.setId(rs.getLong("id"));
        r.setDeviceId(rs.getString("device_id"));
        r.setReadingId(rs.getString("reading_id"));
        r.setVehicleId(rs.getLong("vehicle_id"));
        r.setUserId(rs.getLong("user_id"));
        r.setWheelRotations(rs.getLong("wheel_rotations"));
        r.setDistanceKm(rs.getBigDecimal("distance_km"));
        r.setFuelConsumedLitres(rs.getBigDecimal("fuel_consumed_litres"));
        r.setSpeedKmph(rs.getBigDecimal("speed_kmph"));
        r.setFuelLevelPercent(rs.getBigDecimal("fuel_level_percent"));
        r.setFlowRateLph(rs.getBigDecimal("flow_rate_lph"));
        r.setCalculatedMileageKmpl(rs.getBigDecimal("calculated_mileage_kmpl"));
        r.setSource(rs.getString("source"));
        r.setSimulated(rs.getBoolean("is_simulated"));
        Timestamp rt = rs.getTimestamp("reading_timestamp");
        Timestamp rec = rs.getTimestamp("received_at");
        r.setReadingTimestamp(rt != null ? rt.toInstant() : null);
        r.setReceivedAt(rec != null ? rec.toInstant() : null);
        return r;
    };

    public IotReadingDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean existsByDeviceAndReadingId(String deviceId, String readingId) {
        Integer c = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM iot_readings WHERE device_id = ? AND reading_id = ?",
                Integer.class, deviceId, readingId);
        return c != null && c > 0;
    }

    public IoTReading create(IoTReading r) {
        String sql = """
                INSERT INTO iot_readings
                (device_id, reading_id, vehicle_id, user_id, wheel_rotations, distance_km,
                 fuel_consumed_litres, speed_kmph, fuel_level_percent, flow_rate_lph,
                 calculated_mileage_kmpl, source, is_simulated, reading_timestamp, received_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        KeyHolder kh = new GeneratedKeyHolder();
        Instant now = Instant.now();
        Instant readTs = r.getReadingTimestamp() != null ? r.getReadingTimestamp() : now;
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, r.getDeviceId());
            ps.setString(2, r.getReadingId());
            ps.setLong(3, r.getVehicleId());
            ps.setLong(4, r.getUserId());
            ps.setLong(5, r.getWheelRotations());
            ps.setBigDecimal(6, r.getDistanceKm());
            ps.setBigDecimal(7, r.getFuelConsumedLitres());
            ps.setBigDecimal(8, r.getSpeedKmph());
            if (r.getFuelLevelPercent() != null) ps.setBigDecimal(9, r.getFuelLevelPercent());
            else ps.setNull(9, Types.DECIMAL);
            ps.setBigDecimal(10, r.getFlowRateLph());
            if (r.getCalculatedMileageKmpl() != null) ps.setBigDecimal(11, r.getCalculatedMileageKmpl());
            else ps.setNull(11, Types.DECIMAL);
            ps.setString(12, r.getSource());
            ps.setBoolean(13, r.isSimulated());
            ps.setTimestamp(14, Timestamp.from(readTs));
            ps.setTimestamp(15, Timestamp.from(now));
            return ps;
        }, kh);
        Long id = JdbcKeyHelper.extractId(kh, "id");
        if (id != null) r.setId(id);
        r.setReadingTimestamp(readTs);
        r.setReceivedAt(now);
        return r;
    }

    public List<IoTReading> findByUser(Long userId, Long vehicleId, boolean includeSimulated, int limit) {
        StringBuilder sql = new StringBuilder("""
                SELECT id, device_id, reading_id, vehicle_id, user_id, wheel_rotations, distance_km,
                       fuel_consumed_litres, speed_kmph, fuel_level_percent, flow_rate_lph,
                       calculated_mileage_kmpl, source, is_simulated, reading_timestamp, received_at
                FROM iot_readings WHERE user_id = ?
                """);
        if (!includeSimulated) {
            sql.append(" AND is_simulated = FALSE");
        }
        if (vehicleId != null) {
            sql.append(" AND vehicle_id = ? ORDER BY received_at DESC, id DESC LIMIT ?");
            return jdbcTemplate.query(sql.toString(), ROW_MAPPER, userId, vehicleId, limit);
        }
        sql.append(" ORDER BY received_at DESC, id DESC LIMIT ?");
        return jdbcTemplate.query(sql.toString(), ROW_MAPPER, userId, limit);
    }

    public int deleteSimulatedByUser(Long userId) {
        return jdbcTemplate.update("DELETE FROM iot_readings WHERE user_id = ? AND is_simulated = TRUE", userId);
    }
}

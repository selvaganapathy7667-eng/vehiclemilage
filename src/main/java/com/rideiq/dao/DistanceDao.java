package com.rideiq.dao;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import com.rideiq.model.Distance;

@Repository
public class DistanceDao {

    private final JdbcTemplate jdbcTemplate;

    private static final RowMapper<Distance> ROW_MAPPER = (rs, rowNum) -> {
        Distance d = new Distance();
        d.setDistanceId(rs.getLong("distance_id"));
        d.setVehicleId(rs.getLong("vehicle_id"));
        d.setUserId(rs.getLong("user_id"));
        d.setStartOdometer(rs.getBigDecimal("start_odometer"));
        d.setEndOdometer(rs.getBigDecimal("end_odometer"));
        d.setWheelRotations(rs.getLong("wheel_rotations"));
        d.setWheelCircumferenceM(rs.getBigDecimal("wheel_circumference_m"));
        d.setDistanceTravelledKm(rs.getBigDecimal("distance_travelled_km"));
        Timestamp rec = rs.getTimestamp("recorded_at");
        d.setRecordedAt(rec != null ? rec.toInstant() : null);
        d.setInputSource(rs.getString("input_source"));
        return d;
    };

    public DistanceDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Distance create(Distance d) {
        String sql = """
                INSERT INTO distance_records
                (vehicle_id, user_id, start_odometer, end_odometer, wheel_rotations,
                 wheel_circumference_m, distance_travelled_km, recorded_at, input_source)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        KeyHolder kh = new GeneratedKeyHolder();
        Instant now = d.getRecordedAt() != null ? d.getRecordedAt() : Instant.now();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, d.getVehicleId());
            ps.setLong(2, d.getUserId());
            ps.setBigDecimal(3, d.getStartOdometer());
            ps.setBigDecimal(4, d.getEndOdometer());
            ps.setLong(5, d.getWheelRotations() != null ? d.getWheelRotations() : 0L);
            ps.setBigDecimal(6, d.getWheelCircumferenceM());
            ps.setBigDecimal(7, d.getDistanceTravelledKm());
            ps.setTimestamp(8, Timestamp.from(now));
            ps.setString(9, d.getInputSource() != null ? d.getInputSource() : "MANUAL");
            return ps;
        }, kh);
        Long id = JdbcKeyHelper.extractId(kh, "distance_id");
        if (id != null) d.setDistanceId(id);
        d.setRecordedAt(now);
        return d;
    }

    public List<Distance> findByUserId(Long userId, int limit) {
        return jdbcTemplate.query(
                "SELECT distance_id, vehicle_id, user_id, start_odometer, end_odometer, wheel_rotations, wheel_circumference_m, distance_travelled_km, recorded_at, input_source FROM distance_records WHERE user_id = ? ORDER BY recorded_at DESC, distance_id DESC LIMIT ?",
                ROW_MAPPER, userId, limit);
    }
}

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

import com.rideiq.model.TripEstimate;

@Repository
public class TripEstimateDao {

    private final JdbcTemplate jdbcTemplate;

    private static final RowMapper<TripEstimate> ROW_MAPPER = (rs, rowNum) -> {
        TripEstimate t = new TripEstimate();
        t.setTripId(rs.getLong("trip_id"));
        t.setUserId(rs.getLong("user_id"));
        t.setVehicleId(rs.getLong("vehicle_id"));
        t.setTripName(rs.getString("trip_name"));
        t.setDistance(rs.getBigDecimal("distance"));
        t.setRoundTrip(rs.getBoolean("round_trip"));
        t.setTotalDistance(rs.getBigDecimal("total_distance"));
        t.setEstimatedMileage(rs.getBigDecimal("estimated_mileage"));
        t.setFuelPrice(rs.getBigDecimal("fuel_price"));
        t.setFuelRequired(rs.getBigDecimal("fuel_required"));
        t.setTollCost(rs.getBigDecimal("toll_cost"));
        t.setParkingCost(rs.getBigDecimal("parking_cost"));
        t.setEstimatedCost(rs.getBigDecimal("estimated_cost"));
        t.setPassengerCount(rs.getInt("passenger_count"));
        t.setCostPerPerson(rs.getBigDecimal("cost_per_person"));
        Timestamp created = rs.getTimestamp("created_at");
        t.setCreatedAt(created != null ? created.toInstant() : null);
        return t;
    };

    public TripEstimateDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<TripEstimate> findByUserId(Long userId) {
        String sql = """
                SELECT trip_id, user_id, vehicle_id, trip_name, distance, round_trip, total_distance,
                       estimated_mileage, fuel_price, fuel_required, toll_cost, parking_cost,
                       estimated_cost, passenger_count, cost_per_person, created_at
                FROM trip_estimates WHERE user_id = ?
                ORDER BY created_at DESC, trip_id DESC
                """;
        return jdbcTemplate.query(sql, ROW_MAPPER, userId);
    }

    public Optional<TripEstimate> findByIdAndUserId(Long tripId, Long userId) {
        String sql = """
                SELECT trip_id, user_id, vehicle_id, trip_name, distance, round_trip, total_distance,
                       estimated_mileage, fuel_price, fuel_required, toll_cost, parking_cost,
                       estimated_cost, passenger_count, cost_per_person, created_at
                FROM trip_estimates WHERE trip_id = ? AND user_id = ?
                """;
        return jdbcTemplate.query(sql, ROW_MAPPER, tripId, userId).stream().findFirst();
    }

    public TripEstimate create(TripEstimate t) {
        String sql = """
                INSERT INTO trip_estimates
                (user_id, vehicle_id, trip_name, distance, round_trip, total_distance,
                 estimated_mileage, fuel_price, fuel_required, toll_cost, parking_cost,
                 estimated_cost, passenger_count, cost_per_person, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        KeyHolder kh = new GeneratedKeyHolder();
        Instant now = Instant.now();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, t.getUserId());
            ps.setLong(2, t.getVehicleId());
            ps.setString(3, t.getTripName());
            ps.setBigDecimal(4, t.getDistance());
            ps.setBoolean(5, t.isRoundTrip());
            ps.setBigDecimal(6, t.getTotalDistance());
            ps.setBigDecimal(7, t.getEstimatedMileage());
            ps.setBigDecimal(8, t.getFuelPrice());
            ps.setBigDecimal(9, t.getFuelRequired());
            ps.setBigDecimal(10, t.getTollCost());
            ps.setBigDecimal(11, t.getParkingCost());
            ps.setBigDecimal(12, t.getEstimatedCost());
            ps.setInt(13, t.getPassengerCount());
            ps.setBigDecimal(14, t.getCostPerPerson());
            ps.setTimestamp(15, Timestamp.from(now));
            return ps;
        }, kh);
        Long id = JdbcKeyHelper.extractId(kh, "trip_id");
        if (id != null) {
            t.setTripId(id);
        }
        t.setCreatedAt(now);
        return t;
    }

    public int delete(Long tripId, Long userId) {
        return jdbcTemplate.update("DELETE FROM trip_estimates WHERE trip_id = ? AND user_id = ?", tripId, userId);
    }
}

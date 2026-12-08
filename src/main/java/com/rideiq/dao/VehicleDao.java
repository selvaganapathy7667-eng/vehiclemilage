package com.rideiq.dao;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import com.rideiq.model.Vehicle;

@Repository
public class VehicleDao {

    private final JdbcTemplate jdbcTemplate;

    private static final RowMapper<Vehicle> ROW_MAPPER = (rs, rowNum) -> {
        Vehicle v = new Vehicle();
        v.setVehicleId(rs.getLong("vehicle_id"));
        v.setUserId(rs.getLong("user_id"));
        v.setVehicleName(rs.getString("vehicle_name"));
        v.setBrand(rs.getString("brand"));
        v.setModel(rs.getString("model"));
        v.setRegistrationNumber(rs.getString("registration_number"));
        v.setVehicleType(rs.getString("vehicle_type"));
        v.setFuelType(rs.getString("fuel_type"));
        int year = rs.getInt("manufacturing_year");
        v.setManufacturingYear(rs.wasNull() ? null : year);
        Date purchaseDate = rs.getDate("purchase_date");
        v.setPurchaseDate(purchaseDate != null ? purchaseDate.toLocalDate() : null);
        v.setInitialOdometer(rs.getBigDecimal("initial_odometer"));
        v.setTankCapacity(rs.getBigDecimal("tank_capacity"));
        v.setTargetMileage(rs.getBigDecimal("target_mileage"));
        v.setReserveFuelLevel(rs.getBigDecimal("reserve_fuel_level"));
        v.setImagePath(rs.getString("image_path"));
        Timestamp created = rs.getTimestamp("created_at");
        Timestamp updated = rs.getTimestamp("updated_at");
        v.setCreatedAt(created != null ? created.toInstant() : null);
        v.setUpdatedAt(updated != null ? updated.toInstant() : null);
        return v;
    };

    public VehicleDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Vehicle> findByUserId(Long userId, String search, String vehicleType, String fuelType) {
        StringBuilder sql = new StringBuilder("""
                SELECT vehicle_id, user_id, vehicle_name, brand, model, registration_number,
                       vehicle_type, fuel_type, manufacturing_year, purchase_date,
                       initial_odometer, tank_capacity, target_mileage, reserve_fuel_level,
                       image_path, created_at, updated_at
                FROM vehicles WHERE user_id = ?
                """);
        List<Object> params = new ArrayList<>();
        params.add(userId);

        if (search != null && !search.isBlank()) {
            sql.append(" AND (LOWER(vehicle_name) LIKE ? OR LOWER(brand) LIKE ? OR LOWER(model) LIKE ? OR LOWER(registration_number) LIKE ?)");
            String like = "%" + search.trim().toLowerCase() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (vehicleType != null && !vehicleType.isBlank() && !"ALL".equalsIgnoreCase(vehicleType)) {
            sql.append(" AND UPPER(vehicle_type) = ?");
            params.add(vehicleType.trim().toUpperCase());
        }
        if (fuelType != null && !fuelType.isBlank() && !"ALL".equalsIgnoreCase(fuelType)) {
            sql.append(" AND UPPER(fuel_type) = ?");
            params.add(fuelType.trim().toUpperCase());
        }
        sql.append(" ORDER BY created_at DESC, vehicle_id DESC");
        return jdbcTemplate.query(sql.toString(), ROW_MAPPER, params.toArray());
    }

    public Optional<Vehicle> findByIdAndUserId(Long vehicleId, Long userId) {
        String sql = """
                SELECT vehicle_id, user_id, vehicle_name, brand, model, registration_number,
                       vehicle_type, fuel_type, manufacturing_year, purchase_date,
                       initial_odometer, tank_capacity, target_mileage, reserve_fuel_level,
                       image_path, created_at, updated_at
                FROM vehicles WHERE vehicle_id = ? AND user_id = ?
                """;
        return jdbcTemplate.query(sql, ROW_MAPPER, vehicleId, userId).stream().findFirst();
    }

    public boolean existsByUserAndReg(Long userId, String regNumber, Long excludeVehicleId) {
        if (excludeVehicleId == null) {
            Integer c = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM vehicles WHERE user_id = ? AND UPPER(registration_number) = UPPER(?)",
                    Integer.class, userId, regNumber);
            return c != null && c > 0;
        }
        Integer c = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM vehicles WHERE user_id = ? AND UPPER(registration_number) = UPPER(?) AND vehicle_id <> ?",
                Integer.class, userId, regNumber, excludeVehicleId);
        return c != null && c > 0;
    }

    public Vehicle create(Vehicle v) {
        String sql = """
                INSERT INTO vehicles
                (user_id, vehicle_name, brand, model, registration_number, vehicle_type, fuel_type,
                 manufacturing_year, purchase_date, initial_odometer, tank_capacity, target_mileage,
                 reserve_fuel_level, image_path, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        KeyHolder kh = new GeneratedKeyHolder();
        Instant now = Instant.now();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, v.getUserId());
            ps.setString(2, v.getVehicleName());
            ps.setString(3, v.getBrand());
            ps.setString(4, v.getModel());
            ps.setString(5, v.getRegistrationNumber());
            ps.setString(6, v.getVehicleType());
            ps.setString(7, v.getFuelType());
            if (v.getManufacturingYear() != null) ps.setInt(8, v.getManufacturingYear());
            else ps.setNull(8, Types.INTEGER);
            if (v.getPurchaseDate() != null) ps.setDate(9, Date.valueOf(v.getPurchaseDate()));
            else ps.setNull(9, Types.DATE);
            ps.setBigDecimal(10, v.getInitialOdometer());
            ps.setBigDecimal(11, v.getTankCapacity());
            ps.setBigDecimal(12, v.getTargetMileage());
            ps.setBigDecimal(13, v.getReserveFuelLevel());
            ps.setString(14, v.getImagePath());
            ps.setTimestamp(15, Timestamp.from(now));
            ps.setTimestamp(16, Timestamp.from(now));
            return ps;
        }, kh);
        Long id = JdbcKeyHelper.extractId(kh, "vehicle_id");
        if (id != null) {
            v.setVehicleId(id);
        }
        v.setCreatedAt(now);
        v.setUpdatedAt(now);
        return v;
    }

    public int update(Vehicle v) {
        String sql = """
                UPDATE vehicles
                SET vehicle_name = ?, brand = ?, model = ?, registration_number = ?,
                    vehicle_type = ?, fuel_type = ?, manufacturing_year = ?, purchase_date = ?,
                    initial_odometer = ?, tank_capacity = ?, target_mileage = ?,
                    reserve_fuel_level = ?, image_path = ?, updated_at = ?
                WHERE vehicle_id = ? AND user_id = ?
                """;
        return jdbcTemplate.update(sql,
                v.getVehicleName(),
                v.getBrand(),
                v.getModel(),
                v.getRegistrationNumber(),
                v.getVehicleType(),
                v.getFuelType(),
                v.getManufacturingYear(),
                v.getPurchaseDate() != null ? Date.valueOf(v.getPurchaseDate()) : null,
                v.getInitialOdometer(),
                v.getTankCapacity(),
                v.getTargetMileage(),
                v.getReserveFuelLevel(),
                v.getImagePath(),
                Timestamp.from(Instant.now()),
                v.getVehicleId(),
                v.getUserId());
    }

    public int delete(Long vehicleId, Long userId) {
        return jdbcTemplate.update("DELETE FROM vehicles WHERE vehicle_id = ? AND user_id = ?", vehicleId, userId);
    }
}

package com.rideiq.dao;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import com.rideiq.model.FuelRecord;

@Repository
public class FuelRecordDao {

    private final JdbcTemplate jdbcTemplate;

    private static final RowMapper<FuelRecord> ROW_MAPPER = (rs, rowNum) -> {
        FuelRecord f = new FuelRecord();
        f.setRecordId(rs.getLong("record_id"));
        f.setVehicleId(rs.getLong("vehicle_id"));
        f.setUserId(rs.getLong("user_id"));
        f.setRefillDate(rs.getDate("refill_date").toLocalDate());
        f.setOdometerReading(rs.getBigDecimal("odometer_reading"));
        f.setFuelQuantity(rs.getBigDecimal("fuel_quantity"));
        f.setPricePerUnit(rs.getBigDecimal("price_per_unit"));
        f.setTotalCost(rs.getBigDecimal("total_cost"));
        f.setFullTank(rs.getBoolean("full_tank"));
        f.setFuelStation(rs.getString("fuel_station"));
        f.setStationLocation(rs.getString("station_location"));
        f.setNotes(rs.getString("notes"));
        Timestamp created = rs.getTimestamp("created_at");
        Timestamp updated = rs.getTimestamp("updated_at");
        f.setCreatedAt(created != null ? created.toInstant() : null);
        f.setUpdatedAt(updated != null ? updated.toInstant() : null);
        return f;
    };

    public FuelRecordDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<FuelRecord> findByVehicleChronological(Long vehicleId, Long userId) {
        String sql = """
                SELECT record_id, vehicle_id, user_id, refill_date, odometer_reading,
                       fuel_quantity, price_per_unit, total_cost, full_tank,
                       fuel_station, station_location, notes, created_at, updated_at
                FROM fuel_records
                WHERE vehicle_id = ? AND user_id = ?
                ORDER BY refill_date ASC, odometer_reading ASC, record_id ASC
                """;
        return jdbcTemplate.query(sql, ROW_MAPPER, vehicleId, userId);
    }

    public List<FuelRecord> findFiltered(
            Long userId,
            Long vehicleId,
            LocalDate fromDate,
            LocalDate toDate,
            String search,
            String sortBy,
            String sortDir,
            int offset,
            int limit) {

        StringBuilder sql = new StringBuilder("""
                SELECT fr.record_id, fr.vehicle_id, fr.user_id, fr.refill_date, fr.odometer_reading,
                       fr.fuel_quantity, fr.price_per_unit, fr.total_cost, fr.full_tank,
                       fr.fuel_station, fr.station_location, fr.notes, fr.created_at, fr.updated_at
                FROM fuel_records fr
                JOIN vehicles v ON fr.vehicle_id = v.vehicle_id
                WHERE fr.user_id = ?
                """);
        List<Object> params = new ArrayList<>();
        params.add(userId);
        appendFilterClauses(sql, params, vehicleId, fromDate, toDate, search);

        String orderCol = switch (sortBy == null ? "" : sortBy) {
            case "odometer" -> "fr.odometer_reading";
            case "cost" -> "fr.total_cost";
            case "quantity" -> "fr.fuel_quantity";
            case "price" -> "fr.price_per_unit";
            default -> "fr.refill_date";
        };
        String dir = "ASC".equalsIgnoreCase(sortDir) ? "ASC" : "DESC";
        sql.append(" ORDER BY ").append(orderCol).append(" ").append(dir).append(", fr.record_id ").append(dir);
        sql.append(" LIMIT ? OFFSET ?");
        params.add(limit);
        params.add(offset);

        return jdbcTemplate.query(sql.toString(), ROW_MAPPER, params.toArray());
    }

    public long countFiltered(Long userId, Long vehicleId, LocalDate fromDate, LocalDate toDate, String search) {
        StringBuilder sql = new StringBuilder("""
                SELECT COUNT(*)
                FROM fuel_records fr
                JOIN vehicles v ON fr.vehicle_id = v.vehicle_id
                WHERE fr.user_id = ?
                """);
        List<Object> params = new ArrayList<>();
        params.add(userId);
        appendFilterClauses(sql, params, vehicleId, fromDate, toDate, search);
        Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, params.toArray());
        return count != null ? count : 0L;
    }

    private void appendFilterClauses(StringBuilder sql, List<Object> params,
                                     Long vehicleId, LocalDate fromDate, LocalDate toDate, String search) {
        if (vehicleId != null) {
            sql.append(" AND fr.vehicle_id = ?");
            params.add(vehicleId);
        }
        if (fromDate != null) {
            sql.append(" AND fr.refill_date >= ?");
            params.add(Date.valueOf(fromDate));
        }
        if (toDate != null) {
            sql.append(" AND fr.refill_date <= ?");
            params.add(Date.valueOf(toDate));
        }
        if (search != null && !search.isBlank()) {
            sql.append(" AND (LOWER(COALESCE(fr.fuel_station,'')) LIKE ? OR LOWER(COALESCE(fr.station_location,'')) LIKE ? OR LOWER(COALESCE(fr.notes,'')) LIKE ? OR LOWER(v.vehicle_name) LIKE ?)");
            String like = "%" + search.trim().toLowerCase() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
    }

    public List<FuelRecord> findAllByUser(Long userId) {
        String sql = """
                SELECT record_id, vehicle_id, user_id, refill_date, odometer_reading,
                       fuel_quantity, price_per_unit, total_cost, full_tank,
                       fuel_station, station_location, notes, created_at, updated_at
                FROM fuel_records
                WHERE user_id = ?
                ORDER BY refill_date DESC, odometer_reading DESC, record_id DESC
                """;
        return jdbcTemplate.query(sql, ROW_MAPPER, userId);
    }

    public Optional<FuelRecord> findByIdAndUserId(Long recordId, Long userId) {
        String sql = """
                SELECT record_id, vehicle_id, user_id, refill_date, odometer_reading,
                       fuel_quantity, price_per_unit, total_cost, full_tank,
                       fuel_station, station_location, notes, created_at, updated_at
                FROM fuel_records WHERE record_id = ? AND user_id = ?
                """;
        return jdbcTemplate.query(sql, ROW_MAPPER, recordId, userId).stream().findFirst();
    }

    public FuelRecord create(FuelRecord f) {
        String sql = """
                INSERT INTO fuel_records
                (vehicle_id, user_id, refill_date, odometer_reading, fuel_quantity,
                 price_per_unit, total_cost, full_tank, fuel_station, station_location, notes, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        KeyHolder kh = new GeneratedKeyHolder();
        Instant now = Instant.now();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, f.getVehicleId());
            ps.setLong(2, f.getUserId());
            ps.setDate(3, Date.valueOf(f.getRefillDate()));
            ps.setBigDecimal(4, f.getOdometerReading());
            ps.setBigDecimal(5, f.getFuelQuantity());
            ps.setBigDecimal(6, f.getPricePerUnit());
            ps.setBigDecimal(7, f.getTotalCost());
            ps.setBoolean(8, f.isFullTank());
            ps.setString(9, f.getFuelStation());
            ps.setString(10, f.getStationLocation());
            ps.setString(11, f.getNotes());
            ps.setTimestamp(12, Timestamp.from(now));
            ps.setTimestamp(13, Timestamp.from(now));
            return ps;
        }, kh);
        Long id = JdbcKeyHelper.extractId(kh, "record_id");
        if (id != null) {
            f.setRecordId(id);
        }
        f.setCreatedAt(now);
        f.setUpdatedAt(now);
        return f;
    }

    public int update(FuelRecord f) {
        String sql = """
                UPDATE fuel_records
                SET vehicle_id = ?, refill_date = ?, odometer_reading = ?, fuel_quantity = ?,
                    price_per_unit = ?, total_cost = ?, full_tank = ?, fuel_station = ?,
                    station_location = ?, notes = ?, updated_at = ?
                WHERE record_id = ? AND user_id = ?
                """;
        return jdbcTemplate.update(sql,
                f.getVehicleId(),
                Date.valueOf(f.getRefillDate()),
                f.getOdometerReading(),
                f.getFuelQuantity(),
                f.getPricePerUnit(),
                f.getTotalCost(),
                f.isFullTank(),
                f.getFuelStation(),
                f.getStationLocation(),
                f.getNotes(),
                Timestamp.from(Instant.now()),
                f.getRecordId(),
                f.getUserId());
    }

    public int delete(Long recordId, Long userId) {
        return jdbcTemplate.update("DELETE FROM fuel_records WHERE record_id = ? AND user_id = ?", recordId, userId);
    }

    public boolean existsPossibleDuplicate(Long userId, Long vehicleId, LocalDate date, java.math.BigDecimal totalCost) {
        Integer c = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM fuel_records WHERE user_id = ? AND vehicle_id = ? AND refill_date = ? AND ABS(total_cost - ?) < 1.00",
                Integer.class, userId, vehicleId, Date.valueOf(date), totalCost);
        return c != null && c > 0;
    }
}

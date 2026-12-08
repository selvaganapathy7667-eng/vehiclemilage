package com.rideiq.dao;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import com.rideiq.model.MaintenanceRecord;
import com.rideiq.model.MaintenanceSchedule;

@Repository
public class MaintenanceDao {

    private final JdbcTemplate jdbcTemplate;

    private static final RowMapper<MaintenanceRecord> RECORD_MAPPER = (rs, rowNum) -> {
        MaintenanceRecord m = new MaintenanceRecord();
        m.setMaintenanceId(rs.getLong("maintenance_id"));
        m.setVehicleId(rs.getLong("vehicle_id"));
        m.setUserId(rs.getLong("user_id"));
        m.setMaintenanceType(rs.getString("maintenance_type"));
        m.setServiceDate(rs.getDate("service_date").toLocalDate());
        m.setServiceOdometer(rs.getBigDecimal("service_odometer"));
        Date nextDate = rs.getDate("next_service_date");
        m.setNextServiceDate(nextDate != null ? nextDate.toLocalDate() : null);
        m.setNextServiceOdometer(rs.getBigDecimal("next_service_odometer"));
        m.setMaintenanceCost(rs.getBigDecimal("maintenance_cost"));
        m.setServiceCentre(rs.getString("service_centre"));
        m.setStatus(rs.getString("status"));
        m.setNotes(rs.getString("notes"));
        Timestamp comp = rs.getTimestamp("completed_at");
        Timestamp created = rs.getTimestamp("created_at");
        Timestamp updated = rs.getTimestamp("updated_at");
        m.setCompletedAt(comp != null ? comp.toInstant() : null);
        m.setCreatedAt(created != null ? created.toInstant() : null);
        m.setUpdatedAt(updated != null ? updated.toInstant() : null);
        return m;
    };

    private static final RowMapper<MaintenanceSchedule> SCHEDULE_MAPPER = (rs, rowNum) -> {
        MaintenanceSchedule s = new MaintenanceSchedule();
        s.setScheduleId(rs.getLong("schedule_id"));
        s.setVehicleId(rs.getLong("vehicle_id"));
        s.setUserId(rs.getLong("user_id"));
        s.setMaintenanceType(rs.getString("maintenance_type"));
        int days = rs.getInt("interval_days");
        s.setIntervalDays(rs.wasNull() ? null : days);
        s.setIntervalKm(rs.getBigDecimal("interval_km"));
        s.setReminderDaysBefore(rs.getInt("reminder_days_before"));
        s.setReminderKmBefore(rs.getBigDecimal("reminder_km_before"));
        s.setEnabled(rs.getBoolean("enabled"));
        Timestamp created = rs.getTimestamp("created_at");
        Timestamp updated = rs.getTimestamp("updated_at");
        s.setCreatedAt(created != null ? created.toInstant() : null);
        s.setUpdatedAt(updated != null ? updated.toInstant() : null);
        return s;
    };

    public MaintenanceDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<MaintenanceRecord> findByUserId(Long userId, Long vehicleId) {
        if (vehicleId != null) {
            return jdbcTemplate.query("""
                    SELECT maintenance_id, vehicle_id, user_id, maintenance_type, service_date, service_odometer,
                           next_service_date, next_service_odometer, maintenance_cost, service_centre,
                           status, notes, completed_at, created_at, updated_at
                    FROM maintenance_records WHERE user_id = ? AND vehicle_id = ?
                    ORDER BY service_date DESC, maintenance_id DESC
                    """, RECORD_MAPPER, userId, vehicleId);
        }
        return jdbcTemplate.query("""
                SELECT maintenance_id, vehicle_id, user_id, maintenance_type, service_date, service_odometer,
                       next_service_date, next_service_odometer, maintenance_cost, service_centre,
                       status, notes, completed_at, created_at, updated_at
                FROM maintenance_records WHERE user_id = ?
                ORDER BY service_date DESC, maintenance_id DESC
                """, RECORD_MAPPER, userId);
    }

    public Optional<MaintenanceRecord> findByIdAndUserId(Long maintenanceId, Long userId) {
        return jdbcTemplate.query("""
                SELECT maintenance_id, vehicle_id, user_id, maintenance_type, service_date, service_odometer,
                       next_service_date, next_service_odometer, maintenance_cost, service_centre,
                       status, notes, completed_at, created_at, updated_at
                FROM maintenance_records WHERE maintenance_id = ? AND user_id = ?
                """, RECORD_MAPPER, maintenanceId, userId).stream().findFirst();
    }

    public MaintenanceRecord create(MaintenanceRecord m) {
        String sql = """
                INSERT INTO maintenance_records
                (vehicle_id, user_id, maintenance_type, service_date, service_odometer, next_service_date,
                 next_service_odometer, maintenance_cost, service_centre, status, notes, completed_at, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        KeyHolder kh = new GeneratedKeyHolder();
        Instant now = Instant.now();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, m.getVehicleId());
            ps.setLong(2, m.getUserId());
            ps.setString(3, m.getMaintenanceType());
            ps.setDate(4, Date.valueOf(m.getServiceDate()));
            ps.setBigDecimal(5, m.getServiceOdometer());
            if (m.getNextServiceDate() != null) ps.setDate(6, Date.valueOf(m.getNextServiceDate()));
            else ps.setNull(6, Types.DATE);
            ps.setBigDecimal(7, m.getNextServiceOdometer());
            ps.setBigDecimal(8, m.getMaintenanceCost());
            ps.setString(9, m.getServiceCentre());
            ps.setString(10, m.getStatus());
            ps.setString(11, m.getNotes());
            if (m.getCompletedAt() != null) ps.setTimestamp(12, Timestamp.from(m.getCompletedAt()));
            else ps.setNull(12, Types.TIMESTAMP);
            ps.setTimestamp(13, Timestamp.from(now));
            ps.setTimestamp(14, Timestamp.from(now));
            return ps;
        }, kh);
        Long id = JdbcKeyHelper.extractId(kh, "maintenance_id");
        if (id != null) {
            m.setMaintenanceId(id);
        }
        m.setCreatedAt(now);
        m.setUpdatedAt(now);
        return m;
    }

    public int update(MaintenanceRecord m) {
        String sql = """
                UPDATE maintenance_records
                SET vehicle_id = ?, maintenance_type = ?, service_date = ?, service_odometer = ?,
                    next_service_date = ?, next_service_odometer = ?, maintenance_cost = ?,
                    service_centre = ?, status = ?, notes = ?, completed_at = ?, updated_at = ?
                WHERE maintenance_id = ? AND user_id = ?
                """;
        return jdbcTemplate.update(sql,
                m.getVehicleId(),
                m.getMaintenanceType(),
                Date.valueOf(m.getServiceDate()),
                m.getServiceOdometer(),
                m.getNextServiceDate() != null ? Date.valueOf(m.getNextServiceDate()) : null,
                m.getNextServiceOdometer(),
                m.getMaintenanceCost(),
                m.getServiceCentre(),
                m.getStatus(),
                m.getNotes(),
                m.getCompletedAt() != null ? Timestamp.from(m.getCompletedAt()) : null,
                Timestamp.from(Instant.now()),
                m.getMaintenanceId(),
                m.getUserId());
    }

    public int delete(Long maintenanceId, Long userId) {
        return jdbcTemplate.update("DELETE FROM maintenance_records WHERE maintenance_id = ? AND user_id = ?",
                maintenanceId, userId);
    }

    public List<MaintenanceSchedule> findSchedulesByUser(Long userId, Long vehicleId) {
        if (vehicleId != null) {
            return jdbcTemplate.query("""
                    SELECT schedule_id, vehicle_id, user_id, maintenance_type, interval_days, interval_km,
                           reminder_days_before, reminder_km_before, enabled, created_at, updated_at
                    FROM maintenance_schedules WHERE user_id = ? AND vehicle_id = ?
                    ORDER BY maintenance_type ASC
                    """, SCHEDULE_MAPPER, userId, vehicleId);
        }
        return jdbcTemplate.query("""
                SELECT schedule_id, vehicle_id, user_id, maintenance_type, interval_days, interval_km,
                       reminder_days_before, reminder_km_before, enabled, created_at, updated_at
                FROM maintenance_schedules WHERE user_id = ?
                ORDER BY vehicle_id ASC, maintenance_type ASC
                """, SCHEDULE_MAPPER, userId);
    }

    public Optional<MaintenanceSchedule> findSchedule(Long vehicleId, Long userId, String maintenanceType) {
        return jdbcTemplate.query("""
                SELECT schedule_id, vehicle_id, user_id, maintenance_type, interval_days, interval_km,
                       reminder_days_before, reminder_km_before, enabled, created_at, updated_at
                FROM maintenance_schedules WHERE vehicle_id = ? AND user_id = ? AND maintenance_type = ?
                """, SCHEDULE_MAPPER, vehicleId, userId, maintenanceType).stream().findFirst();
    }

    public MaintenanceSchedule upsertSchedule(MaintenanceSchedule s) {
        Optional<MaintenanceSchedule> existing = findSchedule(s.getVehicleId(), s.getUserId(), s.getMaintenanceType());
        Instant now = Instant.now();
        if (existing.isPresent()) {
            String sql = """
                    UPDATE maintenance_schedules
                    SET interval_days = ?, interval_km = ?, reminder_days_before = ?,
                        reminder_km_before = ?, enabled = ?, updated_at = ?
                    WHERE schedule_id = ? AND user_id = ?
                    """;
            jdbcTemplate.update(sql, s.getIntervalDays(), s.getIntervalKm(), s.getReminderDaysBefore(),
                    s.getReminderKmBefore(), s.isEnabled(), Timestamp.from(now),
                    existing.get().getScheduleId(), s.getUserId());
            s.setScheduleId(existing.get().getScheduleId());
            return s;
        }
        String sql = """
                INSERT INTO maintenance_schedules
                (vehicle_id, user_id, maintenance_type, interval_days, interval_km,
                 reminder_days_before, reminder_km_before, enabled, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        KeyHolder kh = new GeneratedKeyHolder();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, s.getVehicleId());
            ps.setLong(2, s.getUserId());
            ps.setString(3, s.getMaintenanceType());
            if (s.getIntervalDays() != null) ps.setInt(4, s.getIntervalDays());
            else ps.setNull(4, Types.INTEGER);
            ps.setBigDecimal(5, s.getIntervalKm());
            ps.setInt(6, s.getReminderDaysBefore());
            ps.setBigDecimal(7, s.getReminderKmBefore());
            ps.setBoolean(8, s.isEnabled());
            ps.setTimestamp(9, Timestamp.from(now));
            ps.setTimestamp(10, Timestamp.from(now));
            return ps;
        }, kh);
        Long id = JdbcKeyHelper.extractId(kh, "schedule_id");
        if (id != null) {
            s.setScheduleId(id);
        }
        return s;
    }

    public int deleteSchedule(Long scheduleId, Long userId) {
        return jdbcTemplate.update("DELETE FROM maintenance_schedules WHERE schedule_id = ? AND user_id = ?",
                scheduleId, userId);
    }
}

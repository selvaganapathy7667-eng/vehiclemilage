package com.rideiq.dao;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import com.rideiq.model.UserPreference;

@Repository
public class UserPreferenceDao {

    private final JdbcTemplate jdbcTemplate;

    private static final RowMapper<UserPreference> ROW_MAPPER = (rs, rowNum) -> {
        UserPreference p = new UserPreference();
        p.setPreferenceId(rs.getLong("preference_id"));
        p.setUserId(rs.getLong("user_id"));
        p.setAnimationEnabled(rs.getBoolean("animation_enabled"));
        p.setNeonEnabled(rs.getBoolean("neon_enabled"));
        p.setAccentColor(rs.getString("accent_color"));
        p.setDateFormat(rs.getString("date_format"));
        long defVeh = rs.getLong("default_vehicle_id");
        p.setDefaultVehicleId(rs.wasNull() ? null : defVeh);
        p.setNotificationEnabled(rs.getBoolean("notification_enabled"));
        p.setBrowserNotificationsEnabled(rs.getBoolean("browser_notifications_enabled"));
        p.setMileageDropModeratePct(rs.getBigDecimal("mileage_drop_moderate_pct"));
        p.setMileageDropSignificantPct(rs.getBigDecimal("mileage_drop_significant_pct"));
        p.setReserveFuelDefault(rs.getBigDecimal("reserve_fuel_default"));
        Timestamp created = rs.getTimestamp("created_at");
        Timestamp updated = rs.getTimestamp("updated_at");
        p.setCreatedAt(created != null ? created.toInstant() : null);
        p.setUpdatedAt(updated != null ? updated.toInstant() : null);
        return p;
    };

    public UserPreferenceDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<UserPreference> findByUserId(Long userId) {
        String sql = """
                SELECT preference_id, user_id, animation_enabled, neon_enabled, accent_color,
                       date_format, default_vehicle_id, notification_enabled, browser_notifications_enabled,
                       mileage_drop_moderate_pct, mileage_drop_significant_pct, reserve_fuel_default,
                       created_at, updated_at
                FROM user_preferences WHERE user_id = ?
                """;
        return jdbcTemplate.query(sql, ROW_MAPPER, userId).stream().findFirst();
    }

    public UserPreference getOrCreateDefault(Long userId) {
        return findByUserId(userId).orElseGet(() -> {
            UserPreference pref = new UserPreference();
            pref.setUserId(userId);
            Instant now = Instant.now();
            String sql = """
                    INSERT INTO user_preferences
                    (user_id, animation_enabled, neon_enabled, accent_color, date_format, default_vehicle_id,
                     notification_enabled, browser_notifications_enabled, mileage_drop_moderate_pct,
                     mileage_drop_significant_pct, reserve_fuel_default, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, NULL, ?, ?, ?, ?, ?, ?, ?)
                    """;
            jdbcTemplate.update(sql,
                    userId,
                    pref.isAnimationEnabled(),
                    pref.isNeonEnabled(),
                    pref.getAccentColor(),
                    pref.getDateFormat(),
                    pref.isNotificationEnabled(),
                    pref.isBrowserNotificationsEnabled(),
                    pref.getMileageDropModeratePct(),
                    pref.getMileageDropSignificantPct(),
                    pref.getReserveFuelDefault(),
                    Timestamp.from(now),
                    Timestamp.from(now));
            return findByUserId(userId).orElse(pref);
        });
    }

    public int update(UserPreference pref) {
        String sql = """
                UPDATE user_preferences
                SET animation_enabled = ?, neon_enabled = ?, accent_color = ?, date_format = ?,
                    default_vehicle_id = ?, notification_enabled = ?, browser_notifications_enabled = ?,
                    mileage_drop_moderate_pct = ?, mileage_drop_significant_pct = ?, reserve_fuel_default = ?,
                    updated_at = ?
                WHERE user_id = ?
                """;
        return jdbcTemplate.update(sql,
                pref.isAnimationEnabled(),
                pref.isNeonEnabled(),
                pref.getAccentColor(),
                pref.getDateFormat(),
                pref.getDefaultVehicleId(),
                pref.isNotificationEnabled(),
                pref.isBrowserNotificationsEnabled(),
                pref.getMileageDropModeratePct(),
                pref.getMileageDropSignificantPct(),
                pref.getReserveFuelDefault(),
                Timestamp.from(Instant.now()),
                pref.getUserId());
    }
}

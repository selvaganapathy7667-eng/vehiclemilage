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

import com.rideiq.model.NotificationItem;

@Repository
public class NotificationDao {

    private final JdbcTemplate jdbcTemplate;

    private static final RowMapper<NotificationItem> ROW_MAPPER = (rs, rowNum) -> {
        NotificationItem n = new NotificationItem();
        n.setNotificationId(rs.getLong("notification_id"));
        n.setUserId(rs.getLong("user_id"));
        long vid = rs.getLong("vehicle_id");
        n.setVehicleId(rs.wasNull() ? null : vid);
        n.setNotificationType(rs.getString("notification_type"));
        n.setTitle(rs.getString("title"));
        n.setMessage(rs.getString("message"));
        n.setDedupeKey(rs.getString("dedupe_key"));
        n.setRead(rs.getBoolean("is_read"));
        Timestamp created = rs.getTimestamp("created_at");
        n.setCreatedAt(created != null ? created.toInstant() : null);
        return n;
    };

    public NotificationDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<NotificationItem> findByUserId(Long userId, int limit) {
        String sql = """
                SELECT notification_id, user_id, vehicle_id, notification_type, title, message, dedupe_key, is_read, created_at
                FROM notifications WHERE user_id = ?
                ORDER BY is_read ASC, created_at DESC, notification_id DESC
                LIMIT ?
                """;
        return jdbcTemplate.query(sql, ROW_MAPPER, userId, limit);
    }

    public long countUnread(Long userId) {
        Long c = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = FALSE",
                Long.class, userId);
        return c != null ? c : 0L;
    }

    public boolean existsByDedupeKey(Long userId, String dedupeKey) {
        if (dedupeKey == null || dedupeKey.isBlank()) {
            return false;
        }
        Integer c = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND dedupe_key = ?",
                Integer.class, userId, dedupeKey);
        return c != null && c > 0;
    }

    public NotificationItem create(NotificationItem n) {
        String sql = """
                INSERT INTO notifications
                (user_id, vehicle_id, notification_type, title, message, dedupe_key, is_read, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        KeyHolder kh = new GeneratedKeyHolder();
        Instant now = Instant.now();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, n.getUserId());
            if (n.getVehicleId() != null) ps.setLong(2, n.getVehicleId());
            else ps.setNull(2, Types.BIGINT);
            ps.setString(3, n.getNotificationType());
            ps.setString(4, n.getTitle());
            ps.setString(5, n.getMessage());
            ps.setString(6, n.getDedupeKey());
            ps.setBoolean(7, n.isRead());
            ps.setTimestamp(8, Timestamp.from(now));
            return ps;
        }, kh);
        Long id = JdbcKeyHelper.extractId(kh, "notification_id");
        if (id != null) {
            n.setNotificationId(id);
        }
        n.setCreatedAt(now);
        return n;
    }

    public int markRead(Long notificationId, Long userId) {
        return jdbcTemplate.update("UPDATE notifications SET is_read = TRUE WHERE notification_id = ? AND user_id = ?",
                notificationId, userId);
    }

    public int markAllRead(Long userId) {
        return jdbcTemplate.update("UPDATE notifications SET is_read = TRUE WHERE user_id = ? AND is_read = FALSE", userId);
    }

    public int delete(Long notificationId, Long userId) {
        return jdbcTemplate.update("DELETE FROM notifications WHERE notification_id = ? AND user_id = ?",
                notificationId, userId);
    }
}

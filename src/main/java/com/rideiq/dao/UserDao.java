package com.rideiq.dao;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import com.rideiq.model.User;

@Repository
public class UserDao {

    private final JdbcTemplate jdbcTemplate;

    private static final RowMapper<User> ROW_MAPPER = (rs, rowNum) -> {
        User u = new User();
        u.setUserId(rs.getLong("user_id"));
        u.setFullName(rs.getString("full_name"));
        u.setEmail(rs.getString("email"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setPhone(rs.getString("phone"));
        u.setCity(rs.getString("city"));
        Timestamp created = rs.getTimestamp("created_at");
        Timestamp updated = rs.getTimestamp("updated_at");
        u.setCreatedAt(created != null ? created.toInstant() : null);
        u.setUpdatedAt(updated != null ? updated.toInstant() : null);
        return u;
    };

    public UserDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<User> findByEmail(String email) {
        String sql = "SELECT user_id, full_name, email, password_hash, phone, city, created_at, updated_at FROM users WHERE email = ?";
        return jdbcTemplate.query(sql, ROW_MAPPER, email).stream().findFirst();
    }

    public Optional<User> findById(Long userId) {
        String sql = "SELECT user_id, full_name, email, password_hash, phone, city, created_at, updated_at FROM users WHERE user_id = ?";
        return jdbcTemplate.query(sql, ROW_MAPPER, userId).stream().findFirst();
    }

    public boolean existsByEmail(String email) {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users WHERE email = ?", Integer.class, email);
        return count != null && count > 0;
    }

    public User create(User user) {
        String sql = "INSERT INTO users (full_name, email, password_hash, phone, city, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        Instant now = Instant.now();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, user.getFullName());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, user.getPhone());
            ps.setString(5, user.getCity());
            ps.setTimestamp(6, Timestamp.from(now));
            ps.setTimestamp(7, Timestamp.from(now));
            return ps;
        }, keyHolder);
        Long id = JdbcKeyHelper.extractId(keyHolder, "user_id");
        if (id != null) {
            user.setUserId(id);
        }
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        return user;
    }

    public int updateProfile(Long userId, String fullName, String phone, String city) {
        String sql = "UPDATE users SET full_name = ?, phone = ?, city = ?, updated_at = ? WHERE user_id = ?";
        return jdbcTemplate.update(sql, fullName, phone, city, Timestamp.from(Instant.now()), userId);
    }

    public int updatePassword(Long userId, String passwordHash) {
        String sql = "UPDATE users SET password_hash = ?, updated_at = ? WHERE user_id = ?";
        return jdbcTemplate.update(sql, passwordHash, Timestamp.from(Instant.now()), userId);
    }

    public int deleteById(Long userId) {
        return jdbcTemplate.update("DELETE FROM users WHERE user_id = ?", userId);
    }

    public java.util.List<Long> findAllUserIds() {
        return jdbcTemplate.queryForList("SELECT user_id FROM users", Long.class);
    }
}

package com.rideiq.dao;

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

import com.rideiq.model.Budget;

@Repository
public class BudgetDao {

    private final JdbcTemplate jdbcTemplate;

    private static final RowMapper<Budget> ROW_MAPPER = (rs, rowNum) -> {
        Budget b = new Budget();
        b.setBudgetId(rs.getLong("budget_id"));
        b.setUserId(rs.getLong("user_id"));
        long vid = rs.getLong("vehicle_id");
        b.setVehicleId(rs.wasNull() ? null : vid);
        b.setBudgetMonth(rs.getInt("budget_month"));
        b.setBudgetYear(rs.getInt("budget_year"));
        b.setBudgetAmount(rs.getBigDecimal("budget_amount"));
        Timestamp created = rs.getTimestamp("created_at");
        Timestamp updated = rs.getTimestamp("updated_at");
        b.setCreatedAt(created != null ? created.toInstant() : null);
        b.setUpdatedAt(updated != null ? updated.toInstant() : null);
        return b;
    };

    public BudgetDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Budget> findByUserId(Long userId) {
        String sql = """
                SELECT budget_id, user_id, vehicle_id, budget_month, budget_year, budget_amount, created_at, updated_at
                FROM budgets WHERE user_id = ?
                ORDER BY budget_year DESC, budget_month DESC, vehicle_id ASC
                """;
        return jdbcTemplate.query(sql, ROW_MAPPER, userId);
    }

    public List<Budget> findByUserAndPeriod(Long userId, int month, int year) {
        String sql = """
                SELECT budget_id, user_id, vehicle_id, budget_month, budget_year, budget_amount, created_at, updated_at
                FROM budgets WHERE user_id = ? AND budget_month = ? AND budget_year = ?
                ORDER BY vehicle_id ASC
                """;
        return jdbcTemplate.query(sql, ROW_MAPPER, userId, month, year);
    }

    public Optional<Budget> findExact(Long userId, Long vehicleId, int month, int year) {
        if (vehicleId == null) {
            return jdbcTemplate.query("""
                    SELECT budget_id, user_id, vehicle_id, budget_month, budget_year, budget_amount, created_at, updated_at
                    FROM budgets WHERE user_id = ? AND vehicle_id IS NULL AND budget_month = ? AND budget_year = ?
                    """, ROW_MAPPER, userId, month, year).stream().findFirst();
        }
        return jdbcTemplate.query("""
                SELECT budget_id, user_id, vehicle_id, budget_month, budget_year, budget_amount, created_at, updated_at
                FROM budgets WHERE user_id = ? AND vehicle_id = ? AND budget_month = ? AND budget_year = ?
                """, ROW_MAPPER, userId, vehicleId, month, year).stream().findFirst();
    }

    public Optional<Budget> findByIdAndUserId(Long budgetId, Long userId) {
        return jdbcTemplate.query("""
                SELECT budget_id, user_id, vehicle_id, budget_month, budget_year, budget_amount, created_at, updated_at
                FROM budgets WHERE budget_id = ? AND user_id = ?
                """, ROW_MAPPER, budgetId, userId).stream().findFirst();
    }

    public Budget upsert(Budget b) {
        Optional<Budget> existing = findExact(b.getUserId(), b.getVehicleId(), b.getBudgetMonth(), b.getBudgetYear());
        Instant now = Instant.now();
        if (existing.isPresent()) {
            jdbcTemplate.update("UPDATE budgets SET budget_amount = ?, updated_at = ? WHERE budget_id = ? AND user_id = ?",
                    b.getBudgetAmount(), Timestamp.from(now), existing.get().getBudgetId(), b.getUserId());
            b.setBudgetId(existing.get().getBudgetId());
            b.setCreatedAt(existing.get().getCreatedAt());
            b.setUpdatedAt(now);
            return b;
        }
        String sql = """
                INSERT INTO budgets (user_id, vehicle_id, budget_month, budget_year, budget_amount, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        KeyHolder kh = new GeneratedKeyHolder();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, b.getUserId());
            if (b.getVehicleId() != null) ps.setLong(2, b.getVehicleId());
            else ps.setNull(2, Types.BIGINT);
            ps.setInt(3, b.getBudgetMonth());
            ps.setInt(4, b.getBudgetYear());
            ps.setBigDecimal(5, b.getBudgetAmount());
            ps.setTimestamp(6, Timestamp.from(now));
            ps.setTimestamp(7, Timestamp.from(now));
            return ps;
        }, kh);
        Long id = JdbcKeyHelper.extractId(kh, "budget_id");
        if (id != null) {
            b.setBudgetId(id);
        }
        b.setCreatedAt(now);
        b.setUpdatedAt(now);
        return b;
    }

    public int delete(Long budgetId, Long userId) {
        return jdbcTemplate.update("DELETE FROM budgets WHERE budget_id = ? AND user_id = ?", budgetId, userId);
    }
}

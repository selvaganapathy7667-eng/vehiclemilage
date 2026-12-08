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

import com.rideiq.model.AssistantHistory;

@Repository
public class AssistantHistoryDao {

    private final JdbcTemplate jdbcTemplate;

    private static final RowMapper<AssistantHistory> ROW_MAPPER = (rs, rowNum) -> {
        AssistantHistory a = new AssistantHistory();
        a.setConversationId(rs.getLong("conversation_id"));
        a.setUserId(rs.getLong("user_id"));
        a.setUserMessage(rs.getString("user_message"));
        a.setAssistantResponse(rs.getString("assistant_response"));
        a.setDetectedIntent(rs.getString("detected_intent"));
        Timestamp created = rs.getTimestamp("created_at");
        a.setCreatedAt(created != null ? created.toInstant() : null);
        return a;
    };

    public AssistantHistoryDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<AssistantHistory> findRecentByUser(Long userId, int limit) {
        String sql = """
                SELECT conversation_id, user_id, user_message, assistant_response, detected_intent, created_at
                FROM assistant_history WHERE user_id = ?
                ORDER BY created_at DESC, conversation_id DESC
                LIMIT ?
                """;
        return jdbcTemplate.query(sql, ROW_MAPPER, userId, limit);
    }

    public AssistantHistory create(AssistantHistory a) {
        String sql = """
                INSERT INTO assistant_history (user_id, user_message, assistant_response, detected_intent, created_at)
                VALUES (?, ?, ?, ?, ?)
                """;
        KeyHolder kh = new GeneratedKeyHolder();
        Instant now = Instant.now();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, a.getUserId());
            ps.setString(2, a.getUserMessage());
            ps.setString(3, a.getAssistantResponse());
            ps.setString(4, a.getDetectedIntent());
            ps.setTimestamp(5, Timestamp.from(now));
            return ps;
        }, kh);
        Long id = JdbcKeyHelper.extractId(kh, "conversation_id");
        if (id != null) {
            a.setConversationId(id);
        }
        a.setCreatedAt(now);
        return a;
    }

    public int clearByUser(Long userId) {
        return jdbcTemplate.update("DELETE FROM assistant_history WHERE user_id = ?", userId);
    }
}

package com.rideiq.dao;

import java.sql.Date;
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

import com.rideiq.model.ReceiptUpload;

@Repository
public class ReceiptUploadDao {

    private final JdbcTemplate jdbcTemplate;

    private static final RowMapper<ReceiptUpload> ROW_MAPPER = (rs, rowNum) -> {
        ReceiptUpload r = new ReceiptUpload();
        r.setReceiptId(rs.getLong("receipt_id"));
        r.setUserId(rs.getLong("user_id"));
        long recId = rs.getLong("record_id");
        r.setRecordId(rs.wasNull() ? null : recId);
        r.setFileName(rs.getString("file_name"));
        r.setImagePath(rs.getString("image_path"));
        r.setFileHash(rs.getString("file_hash"));
        r.setExtractedText(rs.getString("extracted_text"));
        r.setExtractedStation(rs.getString("extracted_station"));
        Date d = rs.getDate("extracted_date");
        r.setExtractedDate(d != null ? d.toLocalDate() : null);
        r.setExtractedQuantity(rs.getBigDecimal("extracted_quantity"));
        r.setExtractedPrice(rs.getBigDecimal("extracted_price"));
        r.setExtractedTotal(rs.getBigDecimal("extracted_total"));
        r.setScanStatus(rs.getString("scan_status"));
        Timestamp uploaded = rs.getTimestamp("uploaded_at");
        r.setUploadedAt(uploaded != null ? uploaded.toInstant() : null);
        return r;
    };

    public ReceiptUploadDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean existsByUserAndHash(Long userId, String fileHash) {
        Integer c = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM receipt_uploads WHERE user_id = ? AND file_hash = ?",
                Integer.class, userId, fileHash);
        return c != null && c > 0;
    }

    public List<ReceiptUpload> findByUserId(Long userId) {
        String sql = """
                SELECT receipt_id, user_id, record_id, file_name, image_path, file_hash, extracted_text,
                       extracted_station, extracted_date, extracted_quantity, extracted_price, extracted_total,
                       scan_status, uploaded_at
                FROM receipt_uploads WHERE user_id = ?
                ORDER BY uploaded_at DESC, receipt_id DESC LIMIT 50
                """;
        return jdbcTemplate.query(sql, ROW_MAPPER, userId);
    }

    public ReceiptUpload create(ReceiptUpload r) {
        String sql = """
                INSERT INTO receipt_uploads
                (user_id, record_id, file_name, image_path, file_hash, extracted_text,
                 extracted_station, extracted_date, extracted_quantity, extracted_price, extracted_total,
                 scan_status, uploaded_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        KeyHolder kh = new GeneratedKeyHolder();
        Instant now = Instant.now();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, r.getUserId());
            if (r.getRecordId() != null) ps.setLong(2, r.getRecordId());
            else ps.setNull(2, Types.BIGINT);
            ps.setString(3, r.getFileName());
            ps.setString(4, r.getImagePath());
            ps.setString(5, r.getFileHash());
            ps.setString(6, r.getExtractedText());
            ps.setString(7, r.getExtractedStation());
            if (r.getExtractedDate() != null) ps.setDate(8, Date.valueOf(r.getExtractedDate()));
            else ps.setNull(8, Types.DATE);
            ps.setBigDecimal(9, r.getExtractedQuantity());
            ps.setBigDecimal(10, r.getExtractedPrice());
            ps.setBigDecimal(11, r.getExtractedTotal());
            ps.setString(12, r.getScanStatus());
            ps.setTimestamp(13, Timestamp.from(now));
            return ps;
        }, kh);
        Long id = JdbcKeyHelper.extractId(kh, "receipt_id");
        if (id != null) {
            r.setReceiptId(id);
        }
        r.setUploadedAt(now);
        return r;
    }

    public int linkRecord(Long receiptId, Long userId, Long recordId) {
        return jdbcTemplate.update(
                "UPDATE receipt_uploads SET record_id = ?, scan_status = 'CONFIRMED' WHERE receipt_id = ? AND user_id = ?",
                recordId, receiptId, userId);
    }
}

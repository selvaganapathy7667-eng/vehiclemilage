package com.rideiq.dao;

import java.util.Map;

import org.springframework.jdbc.support.KeyHolder;

/**
 * Safely extracts the auto-increment primary key from a Spring KeyHolder across
 * both MySQL 8 (single GENERATED_KEY entry) and H2 MySQL-mode (multiple default columns).
 */
final class JdbcKeyHelper {

    private JdbcKeyHelper() {}

    static Long extractId(KeyHolder keyHolder, String primaryKeyColumn) {
        Map<String, Object> keys = keyHolder.getKeys();
        if (keys != null && !keys.isEmpty()) {
            Object exact = keys.get(primaryKeyColumn);
            if (exact instanceof Number num) {
                return num.longValue();
            }
            for (Map.Entry<String, Object> entry : keys.entrySet()) {
                if (entry.getKey() != null
                        && entry.getKey().equalsIgnoreCase(primaryKeyColumn)
                        && entry.getValue() instanceof Number num) {
                    return num.longValue();
                }
            }
            if (keys.size() == 1) {
                Object only = keys.values().iterator().next();
                if (only instanceof Number num) {
                    return num.longValue();
                }
            }
        }
        Number key = keyHolder.getKey();
        return key != null ? key.longValue() : null;
    }
}

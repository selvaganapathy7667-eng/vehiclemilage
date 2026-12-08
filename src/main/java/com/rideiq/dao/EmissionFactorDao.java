package com.rideiq.dao;

import java.sql.Date;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import com.rideiq.model.EmissionFactor;

@Repository
public class EmissionFactorDao {

    private final JdbcTemplate jdbcTemplate;

    private static final RowMapper<EmissionFactor> ROW_MAPPER = (rs, rowNum) -> {
        EmissionFactor ef = new EmissionFactor();
        ef.setFactorId(rs.getLong("factor_id"));
        ef.setFuelType(rs.getString("fuel_type"));
        ef.setEmissionFactor(rs.getBigDecimal("emission_factor"));
        ef.setMeasurementUnit(rs.getString("measurement_unit"));
        ef.setSource(rs.getString("source"));
        Date d = rs.getDate("source_date");
        ef.setSourceDate(d != null ? d.toLocalDate() : null);
        ef.setNotes(rs.getString("notes"));
        return ef;
    };

    public EmissionFactorDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<EmissionFactor> findAll() {
        return jdbcTemplate.query(
                "SELECT factor_id, fuel_type, emission_factor, measurement_unit, source, source_date, notes FROM emission_factors ORDER BY fuel_type",
                ROW_MAPPER);
    }

    public Optional<EmissionFactor> findByFuelType(String fuelType) {
        return jdbcTemplate.query(
                "SELECT factor_id, fuel_type, emission_factor, measurement_unit, source, source_date, notes FROM emission_factors WHERE UPPER(fuel_type) = UPPER(?)",
                ROW_MAPPER, fuelType).stream().findFirst();
    }
}

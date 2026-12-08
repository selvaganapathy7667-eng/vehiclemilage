-- V2: Documented Fuel-Specific Direct Combustion CO2 Emission Factors
-- H2 & MySQL compatible idempotent insert

INSERT INTO emission_factors (fuel_type, emission_factor, measurement_unit, source, source_date, notes)
SELECT 'PETROL', 2.3100, 'kg CO2/L', 'UK DESNZ/DEFRA Greenhouse Gas Conversion Factors & IPCC', '2024-06-01',
       'Direct tailpipe combustion estimate per litre of petrol/gasoline.'
WHERE NOT EXISTS (SELECT 1 FROM emission_factors WHERE fuel_type = 'PETROL');

INSERT INTO emission_factors (fuel_type, emission_factor, measurement_unit, source, source_date, notes)
SELECT 'DIESEL', 2.6800, 'kg CO2/L', 'UK DESNZ/DEFRA Greenhouse Gas Conversion Factors & IPCC', '2024-06-01',
       'Direct tailpipe combustion estimate per litre of diesel.'
WHERE NOT EXISTS (SELECT 1 FROM emission_factors WHERE fuel_type = 'DIESEL');

INSERT INTO emission_factors (fuel_type, emission_factor, measurement_unit, source, source_date, notes)
SELECT 'CNG', 2.7500, 'kg CO2/kg', 'IPCC Guidelines & India MoEFCC CNG Mass Emission Factor', '2024-06-01',
       'Direct tailpipe combustion estimate per kilogram of compressed natural gas.'
WHERE NOT EXISTS (SELECT 1 FROM emission_factors WHERE fuel_type = 'CNG');

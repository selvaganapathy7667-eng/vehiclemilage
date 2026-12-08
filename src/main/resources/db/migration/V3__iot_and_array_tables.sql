-- V3: IoT Devices, IoT Sensor Readings, Distance Records, and Mileage Records
-- Compatible with MySQL 8 and H2 MySQL-mode

CREATE TABLE IF NOT EXISTS iot_devices (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    device_id VARCHAR(80) NOT NULL,
    user_id BIGINT NOT NULL,
    vehicle_id BIGINT NOT NULL,
    device_name VARCHAR(100) NOT NULL,
    device_secret_hash VARCHAR(255) NOT NULL,
    wheel_circumference_m DECIMAL(6, 3) NOT NULL DEFAULT 1.850,
    flow_calibration_factor DECIMAL(8, 3) NOT NULL DEFAULT 450.000,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    last_seen_at TIMESTAMP NULL,
    last_rssi INT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_iot_device_id UNIQUE (device_id),
    CONSTRAINT fk_iot_dev_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT fk_iot_dev_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (vehicle_id) ON DELETE CASCADE
);

CREATE INDEX idx_iot_dev_user ON iot_devices (user_id, vehicle_id);

CREATE TABLE IF NOT EXISTS iot_readings (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    device_id VARCHAR(80) NOT NULL,
    reading_id VARCHAR(120) NOT NULL,
    vehicle_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    wheel_rotations BIGINT NOT NULL DEFAULT 0,
    distance_km DECIMAL(10, 4) NOT NULL DEFAULT 0.0000,
    fuel_consumed_litres DECIMAL(10, 4) NOT NULL DEFAULT 0.0000,
    speed_kmph DECIMAL(7, 2) NOT NULL DEFAULT 0.00,
    fuel_level_percent DECIMAL(5, 2) NULL,
    flow_rate_lph DECIMAL(8, 3) NOT NULL DEFAULT 0.000,
    calculated_mileage_kmpl DECIMAL(8, 2) NULL,
    source VARCHAR(20) NOT NULL DEFAULT 'IOT',
    is_simulated BOOLEAN NOT NULL DEFAULT FALSE,
    reading_timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    received_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_iot_reading_dedupe UNIQUE (device_id, reading_id),
    CONSTRAINT fk_iot_read_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT fk_iot_read_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (vehicle_id) ON DELETE CASCADE
);

CREATE INDEX idx_iot_read_user_veh ON iot_readings (user_id, vehicle_id, received_at);

CREATE TABLE IF NOT EXISTS distance_records (
    distance_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    vehicle_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    start_odometer DECIMAL(12, 2) NULL,
    end_odometer DECIMAL(12, 2) NULL,
    wheel_rotations BIGINT NOT NULL DEFAULT 0,
    wheel_circumference_m DECIMAL(6, 3) NOT NULL DEFAULT 1.850,
    distance_travelled_km DECIMAL(10, 4) NOT NULL,
    recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    input_source VARCHAR(20) NOT NULL DEFAULT 'MANUAL',
    CONSTRAINT fk_dist_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT fk_dist_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (vehicle_id) ON DELETE CASCADE
);

CREATE INDEX idx_dist_user_veh ON distance_records (user_id, vehicle_id, recorded_at);

CREATE TABLE IF NOT EXISTS mileage_records (
    mileage_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    vehicle_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    record_date DATE NOT NULL,
    distance_km DECIMAL(10, 4) NOT NULL,
    fuel_consumed DECIMAL(10, 4) NOT NULL,
    mileage_value DECIMAL(8, 2) NOT NULL,
    mileage_unit VARCHAR(16) NOT NULL,
    cost_per_km DECIMAL(10, 2) NULL,
    source VARCHAR(30) NOT NULL DEFAULT 'FULL_TANK_MANUAL',
    status VARCHAR(30) NOT NULL DEFAULT 'MEASURED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_mil_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT fk_mil_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (vehicle_id) ON DELETE CASCADE
);

CREATE INDEX idx_mil_user_veh ON mileage_records (user_id, vehicle_id, record_date);

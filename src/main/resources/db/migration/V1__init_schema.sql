-- V1: Initial RideIQ Schema (MySQL 8 & H2 MySQL-mode compatible)

CREATE TABLE IF NOT EXISTS users (
    user_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(180) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    phone VARCHAR(30),
    city VARCHAR(80),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE IF NOT EXISTS vehicles (
    vehicle_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    vehicle_name VARCHAR(100) NOT NULL,
    brand VARCHAR(80) NOT NULL,
    model VARCHAR(80) NOT NULL,
    registration_number VARCHAR(40) NOT NULL,
    vehicle_type VARCHAR(20) NOT NULL,
    fuel_type VARCHAR(20) NOT NULL,
    manufacturing_year INT,
    purchase_date DATE,
    initial_odometer DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    tank_capacity DECIMAL(8, 2) NOT NULL,
    target_mileage DECIMAL(8, 2) NOT NULL,
    reserve_fuel_level DECIMAL(8, 2) NOT NULL DEFAULT 1.50,
    image_path VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_vehicles_user_reg UNIQUE (user_id, registration_number),
    CONSTRAINT fk_vehicles_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE
);

CREATE INDEX idx_vehicles_user ON vehicles (user_id);

CREATE TABLE IF NOT EXISTS fuel_records (
    record_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    vehicle_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    refill_date DATE NOT NULL,
    odometer_reading DECIMAL(12, 2) NOT NULL,
    fuel_quantity DECIMAL(10, 3) NOT NULL,
    price_per_unit DECIMAL(10, 2) NOT NULL,
    total_cost DECIMAL(12, 2) NOT NULL,
    full_tank BOOLEAN NOT NULL DEFAULT TRUE,
    fuel_station VARCHAR(120),
    station_location VARCHAR(120),
    notes VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_fuel_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (vehicle_id) ON DELETE CASCADE,
    CONSTRAINT fk_fuel_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE
);

CREATE INDEX idx_fuel_user_date ON fuel_records (user_id, refill_date);
CREATE INDEX idx_fuel_vehicle_odo ON fuel_records (vehicle_id, refill_date, odometer_reading);

CREATE TABLE IF NOT EXISTS maintenance_records (
    maintenance_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    vehicle_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    maintenance_type VARCHAR(60) NOT NULL,
    service_date DATE NOT NULL,
    service_odometer DECIMAL(12, 2),
    next_service_date DATE,
    next_service_odometer DECIMAL(12, 2),
    maintenance_cost DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    service_centre VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'UPCOMING',
    notes VARCHAR(500),
    completed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_maint_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (vehicle_id) ON DELETE CASCADE,
    CONSTRAINT fk_maint_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE
);

CREATE INDEX idx_maint_user_status ON maintenance_records (user_id, status, next_service_date);

CREATE TABLE IF NOT EXISTS maintenance_schedules (
    schedule_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    vehicle_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    maintenance_type VARCHAR(60) NOT NULL,
    interval_days INT,
    interval_km DECIMAL(10, 2),
    reminder_days_before INT NOT NULL DEFAULT 7,
    reminder_km_before DECIMAL(10, 2) NOT NULL DEFAULT 300.00,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_sched_vehicle_type UNIQUE (vehicle_id, maintenance_type),
    CONSTRAINT fk_sched_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (vehicle_id) ON DELETE CASCADE,
    CONSTRAINT fk_sched_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS budgets (
    budget_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    vehicle_id BIGINT NULL,
    budget_month INT NOT NULL,
    budget_year INT NOT NULL,
    budget_amount DECIMAL(12, 2) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_budget_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT fk_budget_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (vehicle_id) ON DELETE CASCADE
);

CREATE INDEX idx_budget_user_period ON budgets (user_id, budget_year, budget_month);

CREATE TABLE IF NOT EXISTS trip_estimates (
    trip_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    vehicle_id BIGINT NOT NULL,
    trip_name VARCHAR(120) NOT NULL,
    distance DECIMAL(10, 2) NOT NULL,
    round_trip BOOLEAN NOT NULL DEFAULT FALSE,
    total_distance DECIMAL(10, 2) NOT NULL,
    estimated_mileage DECIMAL(8, 2) NOT NULL,
    fuel_price DECIMAL(10, 2) NOT NULL,
    fuel_required DECIMAL(10, 3) NOT NULL,
    toll_cost DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    parking_cost DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    estimated_cost DECIMAL(12, 2) NOT NULL,
    passenger_count INT NOT NULL DEFAULT 1,
    cost_per_person DECIMAL(12, 2) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_trip_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT fk_trip_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (vehicle_id) ON DELETE CASCADE
);

CREATE INDEX idx_trips_user ON trip_estimates (user_id, created_at);

CREATE TABLE IF NOT EXISTS notifications (
    notification_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    vehicle_id BIGINT NULL,
    notification_type VARCHAR(50) NOT NULL,
    title VARCHAR(160) NOT NULL,
    message VARCHAR(500) NOT NULL,
    dedupe_key VARCHAR(180),
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT fk_notif_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (vehicle_id) ON DELETE CASCADE
);

CREATE INDEX idx_notif_user_read ON notifications (user_id, is_read, created_at);
CREATE INDEX idx_notif_dedupe ON notifications (user_id, dedupe_key);

CREATE TABLE IF NOT EXISTS receipt_uploads (
    receipt_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    record_id BIGINT NULL,
    file_name VARCHAR(255) NOT NULL,
    image_path VARCHAR(400) NOT NULL,
    file_hash VARCHAR(64) NOT NULL,
    extracted_text TEXT,
    extracted_station VARCHAR(120),
    extracted_date DATE,
    extracted_quantity DECIMAL(10, 3),
    extracted_price DECIMAL(10, 2),
    extracted_total DECIMAL(12, 2),
    scan_status VARCHAR(30) NOT NULL DEFAULT 'SCANNED',
    uploaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_receipt_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT fk_receipt_record FOREIGN KEY (record_id) REFERENCES fuel_records (record_id) ON DELETE SET NULL
);

CREATE INDEX idx_receipt_user_hash ON receipt_uploads (user_id, file_hash);

CREATE TABLE IF NOT EXISTS assistant_history (
    conversation_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    user_message VARCHAR(1000) NOT NULL,
    assistant_response TEXT NOT NULL,
    detected_intent VARCHAR(60) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_assistant_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE
);

CREATE INDEX idx_assistant_user ON assistant_history (user_id, created_at);

CREATE TABLE IF NOT EXISTS user_preferences (
    preference_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    animation_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    neon_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    accent_color VARCHAR(20) NOT NULL DEFAULT 'BLUE',
    date_format VARCHAR(20) NOT NULL DEFAULT 'dd-MM-yyyy',
    default_vehicle_id BIGINT NULL,
    notification_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    browser_notifications_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    mileage_drop_moderate_pct DECIMAL(5, 2) NOT NULL DEFAULT 10.00,
    mileage_drop_significant_pct DECIMAL(5, 2) NOT NULL DEFAULT 20.00,
    reserve_fuel_default DECIMAL(6, 2) NOT NULL DEFAULT 1.50,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_pref_user UNIQUE (user_id),
    CONSTRAINT fk_pref_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT fk_pref_vehicle FOREIGN KEY (default_vehicle_id) REFERENCES vehicles (vehicle_id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS emission_factors (
    factor_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    fuel_type VARCHAR(20) NOT NULL,
    emission_factor DECIMAL(8, 4) NOT NULL,
    measurement_unit VARCHAR(40) NOT NULL,
    source VARCHAR(200) NOT NULL,
    source_date DATE NOT NULL,
    notes VARCHAR(400),
    CONSTRAINT uk_emission_fuel UNIQUE (fuel_type)
);

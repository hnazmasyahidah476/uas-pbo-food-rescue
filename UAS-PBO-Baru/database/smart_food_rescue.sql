-- =============================================================================
-- Smart Food Rescue & Distribution System (UAS PBO)
-- Skema Database MySQL / MariaDB (XAMPP / phpMyAdmin)
-- =============================================================================

CREATE DATABASE IF NOT EXISTS smart_food_rescue
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE smart_food_rescue;

CREATE TABLE IF NOT EXISTS users (
    user_id VARCHAR(32) PRIMARY KEY,
    role ENUM('ADMIN','DONOR','RECIPIENT','VOLUNTEER') NOT NULL,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL UNIQUE,
    password_hash VARCHAR(128) NOT NULL,
    phone VARCHAR(40) NOT NULL,
    address VARCHAR(255) NOT NULL,
    department VARCHAR(120) NULL,
    donor_type VARCHAR(32) NULL,
    organization_name VARCHAR(150) NULL,
    recipient_type VARCHAR(32) NULL,
    beneficiary_count INT NULL,
    distance_km DOUBLE NULL,
    vehicle_type VARCHAR(80) NULL,
    max_capacity_portions INT NULL,
    available TINYINT(1) NULL,
    completed_deliveries INT NULL,
    created_at DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS donations (
    donation_id VARCHAR(32) PRIMARY KEY,
    donor_id VARCHAR(32) NOT NULL,
    donor_name VARCHAR(150) NOT NULL,
    donor_type VARCHAR(32) NOT NULL,
    created_at DATETIME NOT NULL,
    notes VARCHAR(255) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS food_items (
    item_id VARCHAR(32) PRIMARY KEY,
    donation_id VARCHAR(32) NOT NULL,
    donor_id VARCHAR(32) NOT NULL,
    donor_name VARCHAR(150) NOT NULL,
    food_type ENUM('CookedFood','PackagedFood','FreshProduce') NOT NULL,
    name VARCHAR(150) NOT NULL,
    initial_quantity INT NOT NULL,
    remaining_quantity INT NOT NULL,
    unit VARCHAR(32) NOT NULL,
    weight_kg_per_unit DOUBLE NOT NULL,
    cooked_at DATETIME NULL,
    kept_warm TINYINT(1) NULL,
    expiry_date DATE NULL,
    sealed TINYINT(1) NULL,
    brand VARCHAR(120) NULL,
    harvested_at DATETIME NULL,
    refrigerated TINYINT(1) NULL,
    created_at DATETIME NOT NULL,
    CONSTRAINT fk_item_donation
        FOREIGN KEY (donation_id) REFERENCES donations(donation_id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS distribution_requests (
    request_id VARCHAR(32) PRIMARY KEY,
    recipient_id VARCHAR(32) NOT NULL,
    recipient_name VARCHAR(150) NOT NULL,
    recipient_type VARCHAR(32) NOT NULL,
    preferred_food_type VARCHAR(32) NOT NULL,
    requested_quantity INT NOT NULL,
    fulfilled_quantity INT NOT NULL,
    urgency_level INT NOT NULL,
    beneficiary_count INT NOT NULL,
    distance_km DOUBLE NOT NULL,
    requested_at DATETIME NOT NULL,
    status VARCHAR(32) NOT NULL,
    notes VARCHAR(255) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS distributions (
    distribution_id VARCHAR(32) PRIMARY KEY,
    request_id VARCHAR(32) NOT NULL,
    recipient_id VARCHAR(32) NOT NULL,
    recipient_name VARCHAR(150) NOT NULL,
    donation_id VARCHAR(32) NOT NULL,
    food_item_id VARCHAR(32) NOT NULL,
    food_item_name VARCHAR(150) NOT NULL,
    food_type VARCHAR(32) NOT NULL,
    donor_name VARCHAR(150) NOT NULL,
    quantity INT NOT NULL,
    total_weight_kg DOUBLE NOT NULL,
    priority_score DOUBLE NOT NULL,
    strategy_used VARCHAR(64) NOT NULL,
    volunteer_id VARCHAR(32) NULL,
    volunteer_name VARCHAR(120) NULL,
    status VARCHAR(32) NOT NULL,
    created_at DATETIME NOT NULL,
    assigned_at DATETIME NULL,
    delivered_at DATETIME NULL,
    notes VARCHAR(255) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS rejected_food_logs (
    record_id VARCHAR(32) PRIMARY KEY,
    item_name VARCHAR(150) NOT NULL,
    food_type VARCHAR(32) NOT NULL,
    donor_name VARCHAR(150) NOT NULL,
    quantity INT NOT NULL,
    reason VARCHAR(255) NOT NULL,
    rejected_at DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS app_state (
    config_key VARCHAR(64) PRIMARY KEY,
    config_value VARCHAR(255) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

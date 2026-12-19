CREATE TABLE organization_receiving_windows (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    org_id BIGINT UNSIGNED NOT NULL,
    day_of_week TINYINT NOT NULL,
    open_time TIME NOT NULL,
    close_time TIME NOT NULL,
    closes_next_day BOOLEAN NOT NULL DEFAULT FALSE,
    night_receiving_available BOOLEAN NOT NULL DEFAULT FALSE,
    max_receiving_capacity DECIMAL(12,3) NOT NULL DEFAULT 100.000,
    available_capacity DECIMAL(12,3) NOT NULL DEFAULT 100.000,
    capacity_unit VARCHAR(20) NOT NULL DEFAULT 'PORTION',
    accepted_categories VARCHAR(500) NULL,
    dietary_restrictions VARCHAR(255) NULL,
    immediate_distribution BOOLEAN NOT NULL DEFAULT TRUE,
    storage_capabilities VARCHAR(255) NULL,
    last_confirmed_at DATETIME(6) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_org_window_day UNIQUE (org_id, day_of_week),
    CONSTRAINT fk_window_org FOREIGN KEY (org_id) REFERENCES organizations(id),
    CONSTRAINT ck_window_day CHECK (day_of_week BETWEEN 1 AND 7),
    CONSTRAINT ck_window_cap CHECK (max_receiving_capacity >= 0 AND available_capacity >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE organization_availability_overrides (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    org_id BIGINT UNSIGNED NOT NULL,
    override_date DATE NOT NULL,
    closed BOOLEAN NOT NULL DEFAULT FALSE,
    open_time TIME NULL,
    close_time TIME NULL,
    closes_next_day BOOLEAN NOT NULL DEFAULT FALSE,
    reason VARCHAR(255) NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_org_override_date UNIQUE (org_id, override_date),
    CONSTRAINT fk_override_org FOREIGN KEY (org_id) REFERENCES organizations(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE volunteer_shifts (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id BIGINT UNSIGNED NOT NULL,
    shift_start DATETIME(6) NOT NULL,
    shift_end DATETIME(6) NOT NULL,
    night_rescue BOOLEAN NOT NULL DEFAULT FALSE,
    service_area VARCHAR(100) NULL,
    max_capacity_kg DECIMAL(10,2) NOT NULL DEFAULT 25.00,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_shift_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT ck_shift_status CHECK (status IN ('ACTIVE','COMPLETED','CANCELLED')),
    INDEX idx_shift_user_time (user_id, shift_start, shift_end)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

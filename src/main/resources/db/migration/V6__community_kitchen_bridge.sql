CREATE TABLE kitchen_capabilities (
    org_id BIGINT UNSIGNED NOT NULL,
    max_capacity DECIMAL(12,3) NOT NULL DEFAULT 200.000,
    available_capacity DECIMAL(12,3) NOT NULL DEFAULT 200.000,
    capacity_unit VARCHAR(20) NOT NULL DEFAULT 'PORTION',
    refrigerated_storage BOOLEAN NOT NULL DEFAULT TRUE,
    hot_holding BOOLEAN NOT NULL DEFAULT TRUE,
    ambient_storage BOOLEAN NOT NULL DEFAULT TRUE,
    staff_available BOOLEAN NOT NULL DEFAULT TRUE,
    accepted_categories VARCHAR(500) NULL,
    simulated_demo BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (org_id),
    CONSTRAINT fk_kitchen_cap_org FOREIGN KEY (org_id) REFERENCES organizations(id),
    CONSTRAINT ck_kitchen_cap CHECK (max_capacity >= 0 AND available_capacity >= 0 AND available_capacity <= max_capacity)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE kitchen_partnerships (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    kitchen_org_id BIGINT UNSIGNED NOT NULL,
    partner_ngo_org_id BIGINT UNSIGNED NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_kitchen_partner UNIQUE (kitchen_org_id, partner_ngo_org_id),
    CONSTRAINT fk_kp_kitchen FOREIGN KEY (kitchen_org_id) REFERENCES organizations(id),
    CONSTRAINT fk_kp_partner FOREIGN KEY (partner_ngo_org_id) REFERENCES organizations(id),
    CONSTRAINT ck_kp_status CHECK (status IN ('ACTIVE','INACTIVE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE food_batches (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    batch_code VARCHAR(40) NOT NULL,
    source_listing_id BIGINT UNSIGNED NULL,
    source_reservation_id BIGINT UNSIGNED NULL,
    parent_batch_id BIGINT UNSIGNED NULL,
    kitchen_org_id BIGINT UNSIGNED NOT NULL,
    recipient_ngo_org_id BIGINT UNSIGNED NULL,
    title VARCHAR(200) NOT NULL,
    food_category VARCHAR(80) NOT NULL,
    quantity DECIMAL(12,3) NOT NULL,
    remaining_qty DECIMAL(12,3) NOT NULL,
    unit VARCHAR(20) NOT NULL,
    prepared_at DATETIME(6) NOT NULL,
    received_at DATETIME(6) NOT NULL,
    safe_consumption_deadline DATETIME(6) NOT NULL,
    storage_method VARCHAR(40) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'RECEIVED',
    is_intermediate_transfer BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_batch_code UNIQUE (batch_code),
    CONSTRAINT fk_batch_listing FOREIGN KEY (source_listing_id) REFERENCES food_listings(id),
    CONSTRAINT fk_batch_kitchen FOREIGN KEY (kitchen_org_id) REFERENCES organizations(id),
    CONSTRAINT fk_batch_parent FOREIGN KEY (parent_batch_id) REFERENCES food_batches(id),
    CONSTRAINT ck_batch_qty CHECK (quantity > 0 AND remaining_qty >= 0 AND remaining_qty <= quantity),
    CONSTRAINT ck_batch_status CHECK (status IN ('RECEIVED','STORED','DISTRIBUTED_ONWARD','REJECTED','EXPIRED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE food_inspections (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    batch_id BIGINT UNSIGNED NOT NULL,
    inspector_user_id BIGINT UNSIGNED NOT NULL,
    outcome VARCHAR(30) NOT NULL,
    accepted_qty DECIMAL(12,3) NOT NULL,
    rejected_qty DECIMAL(12,3) NOT NULL DEFAULT 0,
    temperature_c DECIMAL(5,2) NULL,
    rejection_reason VARCHAR(500) NULL,
    notes VARCHAR(500) NULL,
    inspected_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_insp_batch FOREIGN KEY (batch_id) REFERENCES food_batches(id),
    CONSTRAINT fk_insp_user FOREIGN KEY (inspector_user_id) REFERENCES users(id),
    CONSTRAINT ck_insp_outcome CHECK (outcome IN ('IMMEDIATE_DISTRIBUTION','APPROVED_TEMP_STORAGE','REJECTED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE temperature_records (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    batch_id BIGINT UNSIGNED NOT NULL,
    recorded_by_user_id BIGINT UNSIGNED NOT NULL,
    temperature_c DECIMAL(5,2) NOT NULL,
    storage_method VARCHAR(40) NOT NULL,
    recorded_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_temp_batch FOREIGN KEY (batch_id) REFERENCES food_batches(id),
    CONSTRAINT fk_temp_user FOREIGN KEY (recorded_by_user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

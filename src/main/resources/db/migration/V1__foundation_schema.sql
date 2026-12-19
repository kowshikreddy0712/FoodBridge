CREATE TABLE users (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    failed_login_count INT NOT NULL DEFAULT 0,
    locked_until DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT ck_users_role CHECK (role IN ('ADMIN','DONOR','RECIPIENT','VOLUNTEER')),
    CONSTRAINT ck_users_status CHECK (status IN ('ACTIVE','DISABLED','LOCKED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE organizations (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    name VARCHAR(200) NOT NULL,
    type VARCHAR(30) NOT NULL,
    verification_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    service_area VARCHAR(100) NULL,
    contact VARCHAR(255) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT ck_org_type CHECK (type IN ('DONOR_ORG','RECIPIENT_ORG')),
    CONSTRAINT ck_org_verification CHECK (verification_status IN ('PENDING','APPROVED','REJECTED','SUSPENDED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE organization_members (
    org_id BIGINT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    membership_role VARCHAR(20) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (org_id, user_id),
    CONSTRAINT fk_member_org FOREIGN KEY (org_id) REFERENCES organizations(id),
    CONSTRAINT fk_member_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT ck_member_role CHECK (membership_role IN ('OWNER','STAFF'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE food_listings (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    donor_org_id BIGINT UNSIGNED NOT NULL,
    created_by_user_id BIGINT UNSIGNED NOT NULL,
    title VARCHAR(200) NOT NULL,
    category VARCHAR(80) NOT NULL,
    quantity DECIMAL(12,3) NOT NULL,
    unit VARCHAR(20) NOT NULL,
    reserved_qty DECIMAL(12,3) NOT NULL DEFAULT 0,
    prepared_at DATETIME(6) NULL,
    expiry_at DATETIME(6) NOT NULL,
    storage_notes TEXT NULL,
    allergen_status VARCHAR(30) NOT NULL,
    status VARCHAR(20) NOT NULL,
    pickup_area VARCHAR(100) NULL,
    pickup_address VARCHAR(255) NULL,
    attested_by_user_id BIGINT UNSIGNED NULL,
    attested_at DATETIME(6) NULL,
    attestation_version VARCHAR(40) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    published_at DATETIME(6) NULL,
    expired_at DATETIME(6) NULL,
    cancelled_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_listing_org FOREIGN KEY (donor_org_id) REFERENCES organizations(id),
    CONSTRAINT fk_listing_creator FOREIGN KEY (created_by_user_id) REFERENCES users(id),
    CONSTRAINT fk_listing_attester FOREIGN KEY (attested_by_user_id) REFERENCES users(id),
    CONSTRAINT ck_listing_quantity CHECK (quantity > 0),
    CONSTRAINT ck_listing_reserved CHECK (reserved_qty >= 0 AND reserved_qty <= quantity),
    CONSTRAINT ck_listing_unit CHECK (unit IN ('KG','G','L','ML','PORTION','PIECE')),
    CONSTRAINT ck_listing_allergen CHECK (allergen_status IN ('DECLARED','NONE_DECLARED','UNKNOWN')),
    CONSTRAINT ck_listing_status CHECK (status IN ('DRAFT','AVAILABLE','CANCELLED','EXPIRED')),
    INDEX idx_listing_status_expiry (status, expiry_at),
    INDEX idx_listing_org_status (donor_org_id, status),
    INDEX idx_listing_area_category_status (pickup_area, category, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE listing_allergens (
    listing_id BIGINT UNSIGNED NOT NULL,
    allergen VARCHAR(100) NOT NULL,
    PRIMARY KEY (listing_id, allergen),
    CONSTRAINT fk_listing_allergen FOREIGN KEY (listing_id) REFERENCES food_listings(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE listing_change_requests (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    listing_id BIGINT UNSIGNED NOT NULL,
    proposed_by_user_id BIGINT UNSIGNED NOT NULL,
    changes_json JSON NOT NULL,
    status VARCHAR(20) NOT NULL,
    acknowledged_by_user_id BIGINT UNSIGNED NULL,
    created_at DATETIME(6) NOT NULL,
    resolved_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_change_listing FOREIGN KEY (listing_id) REFERENCES food_listings(id),
    CONSTRAINT ck_change_status CHECK (status IN ('PENDING','ACKNOWLEDGED','REJECTED','WITHDRAWN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE reservations (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    listing_id BIGINT UNSIGNED NOT NULL,
    recipient_org_id BIGINT UNSIGNED NOT NULL,
    created_by_user_id BIGINT UNSIGNED NOT NULL,
    requested_qty DECIMAL(12,3) NOT NULL,
    verified_qty DECIMAL(12,3) NULL,
    status VARCHAR(30) NOT NULL,
    hold_expires_at DATETIME(6) NULL,
    verified_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_reservation_listing FOREIGN KEY (listing_id) REFERENCES food_listings(id),
    CONSTRAINT fk_reservation_org FOREIGN KEY (recipient_org_id) REFERENCES organizations(id),
    CONSTRAINT ck_reservation_qty CHECK (requested_qty > 0),
    CONSTRAINT ck_reservation_status CHECK (status IN ('RESERVED','PICKUP_CONFIRMED','COLLECTED','VERIFIED','DISPUTED','CANCELLED','EXPIRED')),
    INDEX idx_reservation_listing_status (listing_id, status),
    INDEX idx_reservation_org_status (recipient_org_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE pickups (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    reservation_id BIGINT UNSIGNED NOT NULL,
    volunteer_id BIGINT UNSIGNED NULL,
    scheduled_at DATETIME(6) NULL,
    collected_at DATETIME(6) NULL,
    status VARCHAR(20) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_pickup_reservation UNIQUE (reservation_id),
    CONSTRAINT fk_pickup_reservation FOREIGN KEY (reservation_id) REFERENCES reservations(id),
    CONSTRAINT fk_pickup_volunteer FOREIGN KEY (volunteer_id) REFERENCES users(id),
    CONSTRAINT ck_pickup_status CHECK (status IN ('PROPOSED','CONFIRMED','COLLECTED','NO_SHOW','CANCELLED')),
    INDEX idx_pickup_volunteer_scheduled (volunteer_id, scheduled_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE donation_verifications (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    pickup_id BIGINT UNSIGNED NOT NULL,
    verification_status VARCHAR(30) NOT NULL,
    donor_confirmed_qty DECIMAL(12,3) NULL,
    recipient_confirmed_qty DECIMAL(12,3) NULL,
    confirmed_code_hash CHAR(64) NULL,
    verification_attempts INT NOT NULL DEFAULT 0,
    discrepancy_note TEXT NULL,
    verified_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_verification_pickup UNIQUE (pickup_id),
    CONSTRAINT fk_verification_pickup FOREIGN KEY (pickup_id) REFERENCES pickups(id),
    CONSTRAINT ck_verification_status CHECK (verification_status IN ('AWAITING_BOTH','AWAITING_DONOR','AWAITING_RECIPIENT','MATCHED','MISMATCHED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE verification_submissions (
    pickup_id BIGINT UNSIGNED NOT NULL,
    party VARCHAR(20) NOT NULL,
    confirmed_qty DECIMAL(12,3) NOT NULL,
    submitted_at DATETIME(6) NOT NULL,
    PRIMARY KEY (pickup_id, party),
    CONSTRAINT fk_submission_pickup FOREIGN KEY (pickup_id) REFERENCES pickups(id),
    CONSTRAINT ck_submission_party CHECK (party IN ('DONOR','RECIPIENT'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE verification_evidence (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    pickup_id BIGINT UNSIGNED NOT NULL,
    uploaded_by_user_id BIGINT UNSIGNED NOT NULL,
    storage_key CHAR(36) NOT NULL,
    media_type VARCHAR(100) NOT NULL,
    sha256 CHAR(64) NOT NULL,
    original_size BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_evidence_storage_key UNIQUE (storage_key),
    CONSTRAINT fk_evidence_pickup FOREIGN KEY (pickup_id) REFERENCES pickups(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE notifications (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id BIGINT UNSIGNED NOT NULL,
    type VARCHAR(40) NOT NULL,
    payload_json JSON NOT NULL,
    read_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES users(id),
    INDEX idx_notification_user_read_created (user_id, read_at, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE notification_outbox (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    dedupe_key VARCHAR(255) NOT NULL,
    notification_type VARCHAR(40) NOT NULL,
    payload_json JSON NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    attempts INT NOT NULL DEFAULT 0,
    next_attempt_at DATETIME(6) NULL,
    sent_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_notification_dedupe UNIQUE (dedupe_key),
    CONSTRAINT ck_outbox_status CHECK (status IN ('PENDING','SENT','FAILED')),
    INDEX idx_outbox_status_attempt (status, next_attempt_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE domain_events (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    aggregate_type VARCHAR(40) NOT NULL,
    aggregate_id VARCHAR(64) NOT NULL,
    actor_user_id BIGINT UNSIGNED NULL,
    from_state VARCHAR(30) NULL,
    to_state VARCHAR(30) NOT NULL,
    occurred_at DATETIME(6) NOT NULL,
    correlation_id VARCHAR(64) NOT NULL,
    payload_json JSON NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_domain_event_aggregate_time (aggregate_type, aggregate_id, occurred_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE idempotency_keys (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id BIGINT UNSIGNED NOT NULL,
    idempotency_key VARCHAR(255) NOT NULL,
    payload_hash CHAR(64) NOT NULL,
    response_status INT NOT NULL,
    response_body JSON NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_idempotency_user_key UNIQUE (user_id, idempotency_key),
    CONSTRAINT fk_idempotency_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE refresh_tokens (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id BIGINT UNSIGNED NOT NULL,
    token_hash CHAR(64) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    revoked_at DATETIME(6) NULL,
    replaced_by_token_hash CHAR(64) NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_refresh_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_refresh_user FOREIGN KEY (user_id) REFERENCES users(id),
    INDEX idx_refresh_user_expiry (user_id, expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE shedlock (
    name VARCHAR(64) NOT NULL,
    lock_until TIMESTAMP(3) NOT NULL,
    locked_at TIMESTAMP(3) NOT NULL,
    locked_by VARCHAR(255) NOT NULL,
    PRIMARY KEY (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

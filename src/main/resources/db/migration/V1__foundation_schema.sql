-- FoodBridge Core Schema (Compatible with MySQL 8 and H2 MySQL mode)

CREATE TABLE organizations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(200) NOT NULL,
    type VARCHAR(30) NOT NULL,
    verification_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    service_area VARCHAR(120) NULL,
    contact_info VARCHAR(255) NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT ck_org_type CHECK (type IN ('DONOR_ORG', 'RECIPIENT_ORG')),
    CONSTRAINT ck_org_verification CHECK (verification_status IN ('PENDING', 'APPROVED', 'REJECTED', 'SUSPENDED'))
);

CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    organization_id BIGINT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT fk_users_org FOREIGN KEY (organization_id) REFERENCES organizations(id),
    CONSTRAINT ck_users_role CHECK (role IN ('ADMIN', 'DONOR', 'RECIPIENT', 'VOLUNTEER')),
    CONSTRAINT ck_users_status CHECK (status IN ('ACTIVE', 'DISABLED'))
);

CREATE TABLE food_listings (
    id BIGINT NOT NULL AUTO_INCREMENT,
    donor_org_id BIGINT NOT NULL,
    created_by_user_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    category VARCHAR(80) NOT NULL,
    quantity DECIMAL(12, 3) NOT NULL,
    reserved_qty DECIMAL(12, 3) NOT NULL DEFAULT 0,
    unit VARCHAR(20) NOT NULL,
    prepared_at TIMESTAMP(6) NULL,
    expiry_at TIMESTAMP(6) NOT NULL,
    storage_notes TEXT NULL,
    allergen_status VARCHAR(20) NOT NULL,
    allergens VARCHAR(500) NULL,
    pickup_area VARCHAR(120) NULL,
    pickup_address VARCHAR(255) NULL,
    donor_attested BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(20) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    published_at TIMESTAMP(6) NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_listing_org FOREIGN KEY (donor_org_id) REFERENCES organizations(id),
    CONSTRAINT fk_listing_creator FOREIGN KEY (created_by_user_id) REFERENCES users(id),
    CONSTRAINT ck_listing_qty CHECK (quantity > 0),
    CONSTRAINT ck_listing_reserved CHECK (reserved_qty >= 0 AND reserved_qty <= quantity),
    CONSTRAINT ck_listing_unit CHECK (unit IN ('KG', 'G', 'L', 'ML', 'PORTION', 'PIECE')),
    CONSTRAINT ck_listing_allergen CHECK (allergen_status IN ('DECLARED', 'NONE_DECLARED', 'UNKNOWN')),
    CONSTRAINT ck_listing_status CHECK (status IN ('DRAFT', 'AVAILABLE', 'CANCELLED', 'EXPIRED'))
);

CREATE INDEX idx_listing_status_expiry ON food_listings (status, expiry_at);
CREATE INDEX idx_listing_org_status ON food_listings (donor_org_id, status);

CREATE TABLE reservations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    listing_id BIGINT NOT NULL,
    recipient_org_id BIGINT NOT NULL,
    created_by_user_id BIGINT NOT NULL,
    requested_qty DECIMAL(12, 3) NOT NULL,
    verified_qty DECIMAL(12, 3) NULL,
    pickup_slot_at TIMESTAMP(6) NULL,
    status VARCHAR(30) NOT NULL,
    hold_expires_at TIMESTAMP(6) NULL,
    verified_at TIMESTAMP(6) NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_res_listing FOREIGN KEY (listing_id) REFERENCES food_listings(id),
    CONSTRAINT fk_res_org FOREIGN KEY (recipient_org_id) REFERENCES organizations(id),
    CONSTRAINT fk_res_creator FOREIGN KEY (created_by_user_id) REFERENCES users(id),
    CONSTRAINT ck_res_qty CHECK (requested_qty > 0),
    CONSTRAINT ck_res_status CHECK (status IN ('RESERVED', 'PICKUP_CONFIRMED', 'COLLECTED', 'VERIFIED', 'DISPUTED', 'CANCELLED', 'EXPIRED'))
);

CREATE INDEX idx_res_listing_status ON reservations (listing_id, status);
CREATE INDEX idx_res_org_status ON reservations (recipient_org_id, status);

CREATE TABLE pickups (
    id BIGINT NOT NULL AUTO_INCREMENT,
    reservation_id BIGINT NOT NULL,
    volunteer_id BIGINT NULL,
    scheduled_at TIMESTAMP(6) NULL,
    collected_at TIMESTAMP(6) NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_pickup_res UNIQUE (reservation_id),
    CONSTRAINT fk_pickup_res FOREIGN KEY (reservation_id) REFERENCES reservations(id),
    CONSTRAINT fk_pickup_volunteer FOREIGN KEY (volunteer_id) REFERENCES users(id),
    CONSTRAINT ck_pickup_status CHECK (status IN ('PROPOSED', 'CONFIRMED', 'IN_TRANSIT', 'COLLECTED', 'CANCELLED'))
);

CREATE INDEX idx_pickup_status ON pickups (status);
CREATE INDEX idx_pickup_volunteer ON pickups (volunteer_id, status);

CREATE TABLE handover_verifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    pickup_id BIGINT NOT NULL,
    confirmation_code_hash VARCHAR(64) NOT NULL,
    donor_confirmed_qty DECIMAL(12, 3) NULL,
    donor_confirmed_at TIMESTAMP(6) NULL,
    recipient_confirmed_qty DECIMAL(12, 3) NULL,
    recipient_confirmed_at TIMESTAMP(6) NULL,
    status VARCHAR(30) NOT NULL,
    discrepancy_note TEXT NULL,
    verified_at TIMESTAMP(6) NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_verif_pickup UNIQUE (pickup_id),
    CONSTRAINT fk_verif_pickup FOREIGN KEY (pickup_id) REFERENCES pickups(id),
    CONSTRAINT ck_verif_status CHECK (status IN ('AWAITING_BOTH', 'AWAITING_DONOR', 'AWAITING_RECIPIENT', 'MATCHED', 'MISMATCHED'))
);

CREATE TABLE verification_evidence (
    id BIGINT NOT NULL AUTO_INCREMENT,
    pickup_id BIGINT NOT NULL,
    uploaded_by_user_id BIGINT NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    media_type VARCHAR(100) NOT NULL,
    sha256 VARCHAR(64) NOT NULL,
    size_bytes BIGINT NOT NULL,
    storage_path VARCHAR(500) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_evidence_pickup FOREIGN KEY (pickup_id) REFERENCES pickups(id),
    CONSTRAINT fk_evidence_user FOREIGN KEY (uploaded_by_user_id) REFERENCES users(id)
);

CREATE TABLE notifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    type VARCHAR(50) NOT NULL,
    title VARCHAR(200) NOT NULL,
    message VARCHAR(500) NOT NULL,
    reference_id BIGINT NULL,
    read_at TIMESTAMP(6) NULL,
    created_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE INDEX idx_notif_user_read ON notifications (user_id, read_at, created_at);

CREATE TABLE audit_events (
    id BIGINT NOT NULL AUTO_INCREMENT,
    entity_type VARCHAR(40) NOT NULL,
    entity_id BIGINT NOT NULL,
    actor_user_id BIGINT NULL,
    action VARCHAR(60) NOT NULL,
    from_state VARCHAR(30) NULL,
    to_state VARCHAR(30) NOT NULL,
    details VARCHAR(500) NULL,
    created_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id)
);

CREATE INDEX idx_audit_entity ON audit_events (entity_type, entity_id, created_at);

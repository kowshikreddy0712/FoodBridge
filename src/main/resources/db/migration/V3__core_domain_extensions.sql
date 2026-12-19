CREATE TABLE areas (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    region VARCHAR(100) NOT NULL,
    city VARCHAR(100) NOT NULL,
    latitude DECIMAL(10,7) NOT NULL,
    longitude DECIMAL(10,7) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_areas_name_city UNIQUE (name, city)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE organizations
    ADD COLUMN category VARCHAR(40) NOT NULL DEFAULT 'GENERAL' AFTER type,
    ADD COLUMN area_id BIGINT UNSIGNED NULL AFTER service_area,
    ADD COLUMN latitude DECIMAL(10,7) NULL AFTER area_id,
    ADD COLUMN longitude DECIMAL(10,7) NULL AFTER latitude,
    ADD COLUMN contact_disclosure_authorized BOOLEAN NOT NULL DEFAULT FALSE AFTER contact,
    ADD CONSTRAINT fk_org_area FOREIGN KEY (area_id) REFERENCES areas(id);

ALTER TABLE food_listings
    ADD COLUMN latitude DECIMAL(10,7) NULL AFTER pickup_address,
    ADD COLUMN longitude DECIMAL(10,7) NULL AFTER latitude,
    ADD COLUMN source_type VARCHAR(30) NOT NULL DEFAULT 'DONOR' AFTER status,
    ADD COLUMN sourcing_visit_id BIGINT UNSIGNED NULL AFTER source_type,
    ADD COLUMN event_id BIGINT UNSIGNED NULL AFTER sourcing_visit_id;

CREATE TABLE volunteer_profiles (
    user_id BIGINT UNSIGNED NOT NULL,
    identity_code VARCHAR(32) NOT NULL,
    area_id BIGINT UNSIGNED NULL,
    service_area VARCHAR(100) NULL,
    vehicle_type VARCHAR(40) NULL,
    max_capacity_kg DECIMAL(10,2) NOT NULL DEFAULT 25.00,
    available_for_sourcing BOOLEAN NOT NULL DEFAULT TRUE,
    night_rescue_available BOOLEAN NOT NULL DEFAULT FALSE,
    latitude DECIMAL(10,7) NULL,
    longitude DECIMAL(10,7) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (user_id),
    CONSTRAINT uq_volunteer_identity_code UNIQUE (identity_code),
    CONSTRAINT fk_volunteer_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_volunteer_area FOREIGN KEY (area_id) REFERENCES areas(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE business_prospects (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    name VARCHAR(200) NOT NULL,
    business_type VARCHAR(40) NOT NULL,
    area_id BIGINT UNSIGNED NULL,
    area_name VARCHAR(100) NULL,
    address VARCHAR(255) NULL,
    latitude DECIMAL(10,7) NULL,
    longitude DECIMAL(10,7) NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PROSPECT',
    discovered_by_user_id BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_prospect_area FOREIGN KEY (area_id) REFERENCES areas(id),
    CONSTRAINT fk_prospect_user FOREIGN KEY (discovered_by_user_id) REFERENCES users(id),
    CONSTRAINT ck_prospect_status CHECK (status IN ('PROSPECT','CONTACTED','ONBOARDED','DECLINED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE sourcing_visits (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    volunteer_user_id BIGINT UNSIGNED NOT NULL,
    prospect_id BIGINT UNSIGNED NULL,
    donor_org_id BIGINT UNSIGNED NULL,
    visited_at DATETIME(6) NOT NULL,
    outcome VARCHAR(30) NOT NULL,
    feedback TEXT NOT NULL,
    collected_qty DECIMAL(12,3) NULL,
    collected_unit VARCHAR(20) NULL,
    stock_listing_id BIGINT UNSIGNED NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_visit_volunteer FOREIGN KEY (volunteer_user_id) REFERENCES users(id),
    CONSTRAINT fk_visit_prospect FOREIGN KEY (prospect_id) REFERENCES business_prospects(id),
    CONSTRAINT fk_visit_donor_org FOREIGN KEY (donor_org_id) REFERENCES organizations(id),
    CONSTRAINT fk_visit_listing FOREIGN KEY (stock_listing_id) REFERENCES food_listings(id),
    CONSTRAINT ck_visit_outcome CHECK (outcome IN ('SURPLUS_COLLECTED','NO_SURPLUS','FOLLOW_UP','DECLINED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE food_requests (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    recipient_org_id BIGINT UNSIGNED NOT NULL,
    created_by_user_id BIGINT UNSIGNED NOT NULL,
    target_donor_org_id BIGINT UNSIGNED NULL,
    area_id BIGINT UNSIGNED NULL,
    area_name VARCHAR(100) NULL,
    title VARCHAR(200) NOT NULL,
    food_category VARCHAR(80) NOT NULL,
    required_qty DECIMAL(12,3) NOT NULL,
    fulfilled_qty DECIMAL(12,3) NOT NULL DEFAULT 0,
    unit VARCHAR(20) NOT NULL,
    people_count INT NULL,
    needed_by DATETIME(6) NOT NULL,
    dietary_notes VARCHAR(500) NULL,
    urgency VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    cross_region_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_req_recipient_org FOREIGN KEY (recipient_org_id) REFERENCES organizations(id),
    CONSTRAINT fk_req_creator FOREIGN KEY (created_by_user_id) REFERENCES users(id),
    CONSTRAINT fk_req_target_donor FOREIGN KEY (target_donor_org_id) REFERENCES organizations(id),
    CONSTRAINT fk_req_area FOREIGN KEY (area_id) REFERENCES areas(id),
    CONSTRAINT ck_req_qty CHECK (required_qty > 0),
    CONSTRAINT ck_req_fulfilled CHECK (fulfilled_qty >= 0),
    CONSTRAINT ck_req_unit CHECK (unit IN ('KG','G','L','ML','PORTION','PIECE')),
    CONSTRAINT ck_req_urgency CHECK (urgency IN ('LOW','MEDIUM','HIGH','CRITICAL')),
    CONSTRAINT ck_req_status CHECK (status IN ('OPEN','PARTIALLY_FULFILLED','FULFILLED','CANCELLED','EXPIRED')),
    INDEX idx_req_status_needed (status, needed_by),
    INDEX idx_req_org_status (recipient_org_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE food_request_offers (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    request_id BIGINT UNSIGNED NOT NULL,
    donor_org_id BIGINT UNSIGNED NOT NULL,
    offered_by_user_id BIGINT UNSIGNED NOT NULL,
    offered_qty DECIMAL(12,3) NOT NULL,
    unit VARCHAR(20) NOT NULL,
    notes VARCHAR(500) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    listing_id BIGINT UNSIGNED NULL,
    reservation_id BIGINT UNSIGNED NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_offer_request FOREIGN KEY (request_id) REFERENCES food_requests(id),
    CONSTRAINT fk_offer_donor_org FOREIGN KEY (donor_org_id) REFERENCES organizations(id),
    CONSTRAINT fk_offer_user FOREIGN KEY (offered_by_user_id) REFERENCES users(id),
    CONSTRAINT ck_offer_qty CHECK (offered_qty > 0),
    CONSTRAINT ck_offer_status CHECK (status IN ('PENDING','ACCEPTED','REJECTED','WITHDRAWN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE ratings (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    rater_user_id BIGINT UNSIGNED NOT NULL,
    rated_org_id BIGINT UNSIGNED NOT NULL,
    reservation_id BIGINT UNSIGNED NOT NULL,
    score INT NOT NULL,
    comment VARCHAR(500) NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_rating_user_reservation UNIQUE (rater_user_id, reservation_id),
    CONSTRAINT fk_rating_user FOREIGN KEY (rater_user_id) REFERENCES users(id),
    CONSTRAINT fk_rating_org FOREIGN KEY (rated_org_id) REFERENCES organizations(id),
    CONSTRAINT fk_rating_res FOREIGN KEY (reservation_id) REFERENCES reservations(id),
    CONSTRAINT ck_rating_score CHECK (score BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE need_reports (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    reported_by_user_id BIGINT UNSIGNED NOT NULL,
    area_id BIGINT UNSIGNED NULL,
    area_name VARCHAR(100) NOT NULL,
    latitude DECIMAL(10,7) NOT NULL,
    longitude DECIMAL(10,7) NOT NULL,
    estimated_people INT NOT NULL,
    food_category VARCHAR(80) NOT NULL,
    urgency VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    notes VARCHAR(500) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_need_user FOREIGN KEY (reported_by_user_id) REFERENCES users(id),
    CONSTRAINT fk_need_area FOREIGN KEY (area_id) REFERENCES areas(id),
    CONSTRAINT ck_need_people CHECK (estimated_people > 0),
    CONSTRAINT ck_need_urgency CHECK (urgency IN ('LOW','MEDIUM','HIGH','CRITICAL')),
    CONSTRAINT ck_need_status CHECK (status IN ('OPEN','ADDRESSED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

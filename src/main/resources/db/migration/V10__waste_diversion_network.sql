CREATE TABLE waste_recovery_facilities (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(180) NOT NULL,
    facility_type VARCHAR(40) NOT NULL,
    area VARCHAR(120) NOT NULL,
    address VARCHAR(255) NOT NULL,
    accepted_waste_categories VARCHAR(255) NOT NULL,
    max_daily_capacity_kg DECIMAL(12,3) NOT NULL DEFAULT 500.000,
    contact_info VARCHAR(160) NULL,
    is_simulated TINYINT NOT NULL DEFAULT 1,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_waste_facilities_area_type (area, facility_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE waste_diversion_records (
    id BIGINT NOT NULL AUTO_INCREMENT,
    facility_id BIGINT NOT NULL,
    donor_org_id BIGINT UNSIGNED NOT NULL,
    listing_id BIGINT UNSIGNED NULL,
    waste_category VARCHAR(60) NOT NULL,
    quantity DECIMAL(12,3) NOT NULL,
    unit VARCHAR(20) NOT NULL,
    diversion_reason VARCHAR(255) NOT NULL,
    recorded_by_user_id BIGINT UNSIGNED NOT NULL,
    diverted_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_waste_diversion_org (donor_org_id, diverted_at),
    CONSTRAINT fk_waste_diversion_facility FOREIGN KEY (facility_id) REFERENCES waste_recovery_facilities(id),
    CONSTRAINT fk_waste_diversion_org FOREIGN KEY (donor_org_id) REFERENCES organizations(id),
    CONSTRAINT fk_waste_diversion_listing FOREIGN KEY (listing_id) REFERENCES food_listings(id),
    CONSTRAINT fk_waste_diversion_user FOREIGN KEY (recorded_by_user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO waste_recovery_facilities
    (name, facility_type, area, address, accepted_waste_categories, max_daily_capacity_kg, contact_info, is_simulated)
VALUES
    ('[Demo] GreenLoop Municipal Composting Hub', 'COMPOSTING', 'Downtown', '42 Eco Park Road, Downtown', 'PRODUCE,BAKERY_WASTE,COOKED_ORGANIC', 1200.000, 'compost-demo@foodbridge.local', 1),
    ('[Demo] BioSpark Anaerobic Digester', 'BIOGAS', 'Central', '18 Industrial Estate, Central', 'COOKED_ORGANIC,DAIRY_ORGANIC,PRODUCE', 2500.000, 'biogas-demo@foodbridge.local', 1),
    ('[Demo] CleanEarth Organic Waste Collectors', 'ORGANIC_COLLECTION', 'Northside', '77 Greenbelt Ave, Northside', 'PRODUCE,BAKERY_WASTE,COOKED_ORGANIC,DAIRY_ORGANIC,PACKAGED_EXPIRED', 1800.000, 'collection-demo@foodbridge.local', 1),
    ('[Demo] Eastside Community Compost Co-op', 'COMPOSTING', 'Eastside', '9 Garden Lane, Eastside', 'PRODUCE,BAKERY_WASTE', 600.000, 'eastcompost-demo@foodbridge.local', 1);

ALTER TABLE food_listings
    ADD COLUMN pickup_district VARCHAR(80) NULL;

CREATE INDEX idx_listing_district_status_expiry
    ON food_listings (pickup_district, status, expiry_at);

CREATE TABLE daily_food_need_reports (
    id BIGINT NOT NULL AUTO_INCREMENT,
    organization_id BIGINT NOT NULL,
    submitted_by_user_id BIGINT NOT NULL,
    district VARCHAR(80) NOT NULL,
    required_meals INT NOT NULL,
    report_date DATE NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_daily_food_need_org_date UNIQUE (organization_id, report_date),
    CONSTRAINT fk_daily_food_need_org FOREIGN KEY (organization_id) REFERENCES organizations(id),
    CONSTRAINT fk_daily_food_need_user FOREIGN KEY (submitted_by_user_id) REFERENCES users(id),
    CONSTRAINT ck_daily_food_need_meals CHECK (required_meals > 0)
);

CREATE INDEX idx_daily_food_need_date_district
    ON daily_food_need_reports (report_date, district);

CREATE TABLE restaurant_order_stats (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    donor_org_id BIGINT UNSIGNED NOT NULL,
    weekday TINYINT NOT NULL,
    time_slot VARCHAR(40) NOT NULL,
    expected_orders DECIMAL(10,2) NOT NULL,
    actual_orders DECIMAL(10,2) NOT NULL,
    observation_count INT NOT NULL DEFAULT 0,
    closing_time TIME NOT NULL,
    simulated_demo BOOLEAN NOT NULL DEFAULT TRUE,
    recorded_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_order_stat_org FOREIGN KEY (donor_org_id) REFERENCES organizations(id),
    CONSTRAINT ck_order_stat_day CHECK (weekday BETWEEN 1 AND 7),
    INDEX idx_order_stat_org_day (donor_org_id, weekday)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

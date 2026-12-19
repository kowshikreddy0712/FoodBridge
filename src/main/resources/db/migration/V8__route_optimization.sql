CREATE TABLE route_plans (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    volunteer_user_id BIGINT UNSIGNED NOT NULL,
    total_distance_km DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    baseline_distance_km DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    distance_saved_km DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    estimated_duration_min INT NOT NULL DEFAULT 0,
    baseline_duration_min INT NOT NULL DEFAULT 0,
    time_saved_min INT NOT NULL DEFAULT 0,
    routing_provider VARCHAR(40) NOT NULL,
    estimated_only BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_route_volunteer FOREIGN KEY (volunteer_user_id) REFERENCES users(id),
    INDEX idx_route_volunteer_created (volunteer_user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE route_stops (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    route_plan_id BIGINT UNSIGNED NOT NULL,
    stop_order INT NOT NULL,
    pickup_id BIGINT UNSIGNED NOT NULL,
    stop_type VARCHAR(20) NOT NULL,
    label VARCHAR(200) NOT NULL,
    latitude DECIMAL(10,7) NULL,
    longitude DECIMAL(10,7) NULL,
    estimated_arrival DATETIME(6) NULL,
    feasible BOOLEAN NOT NULL DEFAULT TRUE,
    infeasible_reason VARCHAR(255) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_stop_plan FOREIGN KEY (route_plan_id) REFERENCES route_plans(id),
    CONSTRAINT fk_stop_pickup FOREIGN KEY (pickup_id) REFERENCES pickups(id),
    CONSTRAINT ck_stop_type CHECK (stop_type IN ('PICKUP','DELIVERY'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE pickup_assignment_history (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    pickup_id BIGINT UNSIGNED NOT NULL,
    volunteer_id BIGINT UNSIGNED NULL,
    action VARCHAR(40) NOT NULL,
    reason VARCHAR(500) NULL,
    occurred_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_pah_pickup FOREIGN KEY (pickup_id) REFERENCES pickups(id),
    CONSTRAINT fk_pah_volunteer FOREIGN KEY (volunteer_id) REFERENCES users(id),
    INDEX idx_pah_pickup_time (pickup_id, occurred_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE custody_transfers (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    pickup_id BIGINT UNSIGNED NOT NULL,
    from_user_id BIGINT UNSIGNED NOT NULL,
    to_user_id BIGINT UNSIGNED NOT NULL,
    reason VARCHAR(500) NOT NULL,
    authorized_by_user_id BIGINT UNSIGNED NOT NULL,
    transferred_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_ct_pickup FOREIGN KEY (pickup_id) REFERENCES pickups(id),
    CONSTRAINT fk_ct_from FOREIGN KEY (from_user_id) REFERENCES users(id),
    CONSTRAINT fk_ct_to FOREIGN KEY (to_user_id) REFERENCES users(id),
    CONSTRAINT fk_ct_auth FOREIGN KEY (authorized_by_user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE pickups
    ADD COLUMN needs_backup BOOLEAN NOT NULL DEFAULT FALSE AFTER status,
    ADD COLUMN assignment_deadline DATETIME(6) NULL AFTER needs_backup;

ALTER TABLE food_listings
    ADD COLUMN passport_ref CHAR(36) NULL AFTER event_id,
    ADD CONSTRAINT uq_listing_passport UNIQUE (passport_ref);

ALTER TABLE food_batches
    ADD COLUMN passport_ref CHAR(36) NULL AFTER batch_code,
    ADD CONSTRAINT uq_batch_passport UNIQUE (passport_ref);

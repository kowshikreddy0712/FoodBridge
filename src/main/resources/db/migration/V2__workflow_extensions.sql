ALTER TABLE food_listings
    ADD COLUMN photo_url VARCHAR(500) NULL AFTER pickup_address;

ALTER TABLE reservations
    ADD COLUMN confirmation_code_hash CHAR(64) NULL AFTER hold_expires_at;

ALTER TABLE pickups
    ADD COLUMN proposed_by VARCHAR(20) NULL AFTER scheduled_at,
    ADD COLUMN slot_notes VARCHAR(500) NULL AFTER proposed_by;

-- Secondary indexes supporting hot read/scheduler queries introduced across V1-V10 modules.
CREATE INDEX idx_change_request_listing_status ON listing_change_requests (listing_id, status);
CREATE INDEX idx_reservation_status_hold ON reservations (status, hold_expires_at);
CREATE INDEX idx_evidence_pickup_created ON verification_evidence (pickup_id, created_at);
CREATE INDEX idx_pickup_backup_schedule ON pickups (needs_backup, status, scheduled_at);
CREATE INDEX idx_order_stat_org_recorded ON restaurant_order_stats (donor_org_id, recorded_at);
CREATE INDEX idx_batch_kitchen_created ON food_batches (kitchen_org_id, created_at);
CREATE INDEX idx_window_org_day ON organization_receiving_windows (org_id, day_of_week);
CREATE INDEX idx_override_org_date ON organization_availability_overrides (org_id, override_date);

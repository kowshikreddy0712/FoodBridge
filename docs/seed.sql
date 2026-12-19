-- Representative SQL verification / seed reference
-- Note: Password hashes in production/dev are generated via BCrypt by DemoDataSeeder.
-- Run the backend with SPRING_PROFILES_ACTIVE=dev to automatically seed demo accounts and sample workflows.

SELECT id, name, email, role, status FROM users;
SELECT id, name, type, verification_status, service_area FROM organizations;
SELECT id, title, category, quantity, reserved_qty, unit, status, expiry_at FROM food_listings;
SELECT id, listing_id, recipient_org_id, requested_qty, verified_qty, status FROM reservations;
SELECT id, pickup_id, verification_status, donor_confirmed_qty, recipient_confirmed_qty, discrepancy_note FROM donation_verifications;

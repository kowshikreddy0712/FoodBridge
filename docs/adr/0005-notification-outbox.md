---
name: 0005-notification-outbox
description: Transactional notification outbox with dedupe_key
---
# ADR 0005: Notification Outbox with Deduplication

## Status
Accepted

## Context
The FoodBridge backend must send notifications for various events (listing expiry, reservation updates, pickup confirmations, etc.) without sending duplicate alerts. The specification requires that notifications be created through a transactional outbox row written in the same transaction as the triggering change, with a UNIQUE dedupe_key to prevent duplicates at the DB level.

## Decision
- **Outbox pattern**: Every state change that triggers a notification writes a row to a `notification_outbox` table (or single table with status + dedupe_key column) in the same DB transaction as the triggering change.
- **Dedupe key pattern**: `TYPE:aggregateId:userId[:version]` - UNIQUE constraint in the database.
- **Dispatcher**: A separate poller (every 30s, batches of 100) reads rows with status `PENDING` and attempts to send them. On success, status changes to `SENT`; on failure, `FAILED` with exponential backoff (max 5 attempts).
- **Notification types**: NEW_URGENT_LISTING, RESERVATION_CREATED, PICKUP_PROPOSED, PICKUP_CONFIRMED, VOLUNTEER_ASSIGNED, COLLECTION_RECORDED, VERIFICATION_REQUESTED, DISCREPANCY_OPENED, LISTING_EXPIRED, CHANGE_REQUESTED, EVIDENCE_UPLOADED.
- **Mock adapter**: Default implementation logs and stores notifications. Email adapter exists only behind a profile flag and reads credentials from environment variables.

## Rationale
- The outbox pattern guarantees that notifications are sent exactly once, even if the transaction commits but the external dispatcher fails before sending.
- The dedupe_key UNIQUE constraint at the DB level ensures that even if the dispatcher crashes and restarts, it will never send duplicate notifications.
- Separating the dispatcher from the business logic keeps the API endpoints fast and avoids timeouts.

## Consequences
- **Pros**: Zero duplicate notifications at DB level; exactly-once semantics; fast API responses (no external calls in transaction); flexible dispatcher implementation; can switch from mock to email adapter via profile flag.
- **Cons**: Requires additional DB table/schema; dispatcher component must be running for notifications to be delivered.

## Related Invariants
- I9: Notifications created through transactional outbox row with UNIQUE dedupe_key

## ADR Location
`docs/adr/0005-notification-outbox.md`

## Default Choices Applied (from OPEN_QUESTIONS.md)
- Question 22: Meal conversion factor configurable, default unset. Report shows "not configured" until set. Never stored as verified metric.
- Question 21: Urgent = expiry_at within URGENT_WINDOW_HOURS (configurable).
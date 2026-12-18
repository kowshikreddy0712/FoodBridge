---
name: 0008-idempotency
description: Idempotency key design for reservation and API operations
---
# ADR 0008: Idempotency Key Design for Reservation and API Operations

## Status
Accepted

## Context
The FoodBridge backend must support idempotent operations to prevent duplicate reservations and actions when clients retry requests due to network timeouts or retries. The specification requires an Idempotency-Key header for the reserve endpoint and defines behavior for same-key reuse.

## Decision
- **Idempotency-Key header**: 
  - Required for `POST /api/listings/{id}/reservations`.
  - Format: UUID v4 or cryptographically random string.
  - Lookup key: `(user_id, idempotency_key)` pair.

- **Same key + same payload hash**: 
  - Returns the original response (304 or 200 with cached response body).
  - Client can avoid re-sending the body if they saved the previous response.

- **Same key + different payload**: 
  - Returns HTTP 409 (Conflict) with error code `IDEMPOTENCY_KEY_REUSE_DIFFERENT_PAYLOAD`.
  - Prevents a malicious or buggy client from changing the request and retrying.

- **No key provided**: 
  - Request proceeds normally (not idempotent).
  - Server does not cache the response for non-idempotent requests.

- **Server-side cache**: 
  - Store response with: `(user_id, idempotency_key, payload_hash, response_body, response_status)`.
  - TTL: Configurable, default 24 hours (aligned with reservation hold window).
  - Cache key indexed by `(user_id, idempotency_key)`.

- **Cache eviction**: 
  - Keyset-paginated cleanup during off-peak hours.
  - Manual cleanup via admin API if needed.

- **Other endpoints supporting idempotency**: 
  - `POST /api/organizations` (register - same key + same org name returns existing pending org).
  - `PATCH /api/admin/organizations/{id}/verification` (same key tracks approval state).
  - `POST /api/pickups/{id}/confirm-collection` (same key prevents double confirmation).

## Rationale
- Idempotency is critical for the reserve endpoint because network timeouts may cause clients to retry, potentially creating duplicate reservations that violate invariant I1 (reserved_qty <= quantity).
- The same-key/different-payload 409 response prevents a specific class of bugs where clients retry with modified parameters.
- Caching same-key/same-payload responses improves UX for clients handling retries gracefully.

## Consequences
- **Pros**: Prevents duplicate reservations under retries; improves client UX; standardized approach across multiple endpoints; 409 on different payload clearly signals the error.
- **Cons**: Requires server-side cache storage; adds a header requirement to the reserve endpoint; cache must be properly evicted to avoid memory leaks.

## Related Invariants
- I1: 0 <= reserved_qty <= quantity at all times (idempotency prevents double-counting)
- I2: listing.reserved_qty == SUM(requested_qty) over ACTIVE reservations (reconciliation depends on no duplicates)

## ADR Location
`docs/adr/0008-idempotency.md`

## Default Choices Applied (from OPEN_QUESTIONS.md)
- Question 10: Explicit mapping table: 409 = state or quantity conflict. 422 = business-rule violation.
- Concurrency strategy: Pessimistic locking for reserve hot path, optimistic locking for edits.
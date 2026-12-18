---
name: 0001-locking-strategy
description: Locking strategy for reservation concurrency
---
# ADR 0001: Locking Strategy for Reservation Concurrency

## Status
Accepted

## Context
The FoodBridge backend must prevent over-reservation of limited food quantities when multiple recipients attempt to reserve simultaneously. The concurrency design specifies two locking strategies:

1. **Pessimistic locking** for the reserve hot path (high contention on last units)
2. **Optimistic locking** for listing edits (low contention, better UX)

## Decision
- **Reserve operation**: Use `@Transactional` with `PESSIMISTIC_WRITE` lock on the `food_listings` row via `SELECT ... FOR UPDATE` with a 3-second lock timeout. Lock timeout exception maps to HTTP 409 (Conflict) with retryable error code.
- **Listing edits**: Use `@Version` optimistic locking. Stale version returns 409 (OptimisticLockException).

## Rationale
- Pessimistic locking is necessary for the reserve path because contention is highest on the final available units, and the `quantity - reserved_qty >= requested_qty` conditional update must be atomic with the lock held.
- Optimistic locking for edits provides better UX (no thread blockage) and is suitable since edit contention is lower (only one donor editing their own listing).

## Consequences
- **Pros**: Guarantees invariant I1 (0 <= reserved_qty <= quantity) even under extreme concurrency; proven by ConcurrencyIT (50 threads reserving from quantity 10 -> exactly 10 succeed).
- **Cons**: 3-second lock timeout may cause 409 errors under extreme load; clients must implement exponential backoff on 409 responses.

## Related Invariants
- I1: 0 <= reserved_qty <= quantity on every listing at all times
- I2: listing.reserved_qty == SUM(requested_qty) over ACTIVE reservations

## ADR Location
`docs/adr/0001-locking-strategy.md`
---
name: 0002-state-model
description: State model for listings, reservations, pickups, and verifications
---
# ADR 0002: State Model Design

## Status
Accepted

## Context
The FoodBridge specification defines exact state machines for Listing, Reservation, Pickup, and Verification entities. The challenge is that a single listing status cannot model multiple simultaneous reservations.

## Decision
- **Listing status** (stored in DB, client-facing names kept): DRAFT, AVAILABLE, CANCELLED, EXPIRED
  - Derived (not stored): `remaining = quantity - reserved_qty`
  - Derived label: OPEN (remaining > 0), FULLY_RESERVED (remaining = 0)
  - Terminal: CANCELLED, EXPIRED
  - Transitions: DRAFT->AVAILABLE (publish), DRAFT->CANCELLED, AVAILABLE->CANCELLED (donor, no active reservations or through ListingChangeRequest), AVAILABLE->EXPIRED (scheduler)

- **Reservation status**: RESERVED, PICKUP_CONFIRMED, COLLECTED, VERIFIED, DISPUTED, CANCELLED, EXPIRED
  - ACTIVE set: RESERVED, PICKUP_CONFIRMED, COLLECTED, DISPUTED
  - Any ACTIVE reservation leaving the ACTIVE set releases its requested_qty from listing.reserved_qty in the same transaction
  - On VERIFIED: leftover (requested - verified) released back to listing if AVAILABLE and not past expiry; otherwise counted as unfulfilled

- **Pickup status**: PROPOSED, CONFIRMED, COLLECTED, NO_SHOW, CANCELLED
  - PROPOSED->PROPOSED (counter-proposal, new slot versioned)
  - PROPOSED->CONFIRMED
  - CONFIRMED->COLLECTED
  - CONFIRMED->NO_SHOW (admin/scheduler after slot + grace period)
  - PROPOSED|CONFIRMED->CANCELLED

- **Verification status**: AWAITING_BOTH, AWAITING_DONOR, AWAITING_RECIPIENT, MATCHED, MISMATCHED
  - MATCHED->reservation VERIFIED
  - MISMATCHED->reservation DISPUTED

- **Change request status**: PENDING, ACKNOWLEDGED, REJECTED, WITHDRAWN
  - Critical edits (quantity reduction below reserved, deadline, allergens, pickup location) go through PENDING
  - Non-critical edits (storage_notes, title typo) apply immediately

## Rationale
- Separating the listing status from the reservation lifecycle allows multiple recipients to reserve partial quantities from the same listing while maintaining clear state tracking.
- The derived `remaining` quantity prevents over-reservation at the application level even when the stored `reserved_qty` accumulates.
- Three separate state machines (listing, reservation, pickup) avoid the impedance mismatch of trying to model all workflows in a single status field.

## Consequences
- **Pros**: Clear separation of concerns; supports partial reservations; each lifecycle can evolve independently; matches the spec's requirement for distinct listed/reserved/collected/verified quantities.
- **Cons**: More complex query logic (need to join reservation to compute remaining); derived state must be kept in sync via transactions.

## Related Invariants
- I1: 0 <= reserved_qty <= quantity at all times
- I2: listing.reserved_qty == SUM(requested_qty) over ACTIVE reservations

## ADR Location
`docs/adr/0002-state-model.md`
---
name: 0006-metric-definitions
description: Impact report metric definitions and limitations
---
# ADR 0006: Impact Report Metric Definitions and Limitations

## Status
Accepted

## Context
The FoodBridge platform must report auditable SDG indicators that distinguish between listed, reserved, collected, and verified quantities. The specification requires precise metric definitions with clear limitations to avoid implying societal outcomes from application activity alone.

## Decision
### Metric Definitions (all counts and quantities are per-unit; never sum across units)

1. **listed**: 
   - Count and quantity per unit of listings with `published_at` in the date range.
   - Basis: `published_at`.
   - Drafts and cancelled-before-publish excluded.
   - Formula: `COUNT(*)` and `SUM(quantity)` grouped by unit.

2. **reserved**: 
   - Active reservation quantity created in the date range.
   - Includes reservations with status: RESERVED, PICKUP_CONFIRMED, COLLECTED, DISPUTED.
   - Formula: `SUM(reserved_qty)` from `food_listings` joined with `reservations` where reservation created_at in range.

3. **verified**: 
   - **THE ONLY redistribution figure**. Sum of `verified_qty` where the associated reservation is `VERIFIED` and `verified_at` is in the date range.
   - Must not be mixed with listed, reserved, expired, or collected-unverified quantities in any single metric field.
   - Formula: `SUM(donation_verification.verified_qty)` where reservation.status = 'VERIFIED' AND donation_verification.verified_at in range.

4. **disputed**: 
   - Quantity in DISPUTED reservations (shown separately from verified).
   - Formula: `SUM(reserved_qty)` from reservations where status = 'DISPUTED'.

5. **collected_unverified**: 
   - COLLECTED reservations past the verification window (no verification yet, past grace period).
   - Formula: Reservations where status = 'COLLECTED' AND collected_at < now - VERIFICATION_GRACE_HOURS AND verified_at IS NULL.

6. **expired**: 
   - Unreserved quantity whose listing `expired_at` is in the date range.
   - Formula: Listings where status = 'EXPIRED' AND expired_at in range AND reserved_qty = 0 (or all unreserved portion).

7. **unfulfilled**: 
   - Leftover released after verification or expiry.
   - Formula: `(reservation.requested_qty - reservation.verified_qty)` for VERIFIED reservations + leftover from EXPIRED reservations.

8. **completed_pickups**: 
   - Pickups with status COLLECTED or VERIFIED in the date range.
   - Formula: `COUNT(pickups)` where status IN ('COLLECTED', 'VERIFIED') AND collected_at in range.

9. **avg_time_to_collection_minutes**: 
   - Mean of `(collected_at - reservation.created_at)` over COLLECTED or VERIFIED reservations in range.
   - Null if no matching records.
   - Formula: `AVG(EXTRACT(EPOCH FROM (collected_at - reservation.created_at)) / 60)`.

10. **meals_estimate**: 
    - Only when `MEALS_PER_UNIT_<UNIT>` is configured.
    - Response includes the factor, the assumption text and `"estimate": true`.
    - Never mixed into verified figures.
    - Otherwise the response says `"not configured"`.

### Reporting Scope
- **Donors**: See reports for their own listings (filtered by `donor_org_id`).
- **Recipients**: See reports for their own reservations (filtered by `recipient_org_id`).
- **ADMIN**: See everything with optional `org_id` filter.

### Date Filter Boundaries
- `from` and `to` are **inclusive** boundaries.
- Invalid range (from > to) returns HTTP 400.
- Each metric uses its own appropriate date field (see definitions above).

### Limitations and Assumptions (must be documented in all reports)
1. Reports count recorded events only - do not claim societal or environmental outcomes.
2. Meal estimates are configurable assumptions, not verified metrics.
3. Mixed units are never summed; each unit is reported separately.
4. Only VERIFIED quantity counts toward redistribution metrics.
5. Disputed and unverified quantities are shown as separate, labeled figures.
6. All assumptions must be documented for any estimate.

### CSV Export Format
- Mirrors the JSON response structure.
- Includes a metadata header row: `generated_at, filters, definition_version`.
- Per-unit groups are preserved; no cross-unit summation.

## Related Invariants
- I7: Only VERIFIED quantities count toward redistribution metrics
- I2: listing.reserved_qty == SUM(requested_qty) over ACTIVE reservations

## ADR Location
`docs/adr/0006-metric-definitions.md`

## Default Choices Applied (from OPEN_QUESTIONS.md)
- Question 22: Meal conversion factor configurable, default unset. Report shows "not configured" until set. Never stored as verified metric.
- Question 16: Report date-filter basis: listed by listing.created_at, verified by verified_at, expired by expired_at. Document per metric.
- Question 15: "Average time-to-collection" defined as mean(collected_at - reservation.created_at) over COLLECTED or VERIFIED reservations.
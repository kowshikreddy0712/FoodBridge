---
name: metrics
description: Impact report metric definitions and limitations
---
# FoodBridge Impact Report Metric Definitions and Limitations

## Overview
FoodBridge provides auditable SDG indicators (SDG 2: Zero Hunger, SDG 12: Responsible Consumption and Production) based strictly on recorded platform events. We never equate listed food with food actually delivered.

## Metric Definitions
1. **listed**: Count and quantity per unit of listings with `published_at` in range (basis: `published_at`). Drafts and cancelled-before-publish excluded.
2. **reserved**: Active reservation quantity created in range.
3. **verified**: Sum of verified quantity where reservation is `VERIFIED` and `verified_at` in range. **THE ONLY redistribution figure.**
4. **disputed**: Quantity in `DISPUTED` reservations (shown separately).
5. **collected_unverified**: `COLLECTED` reservations past the verification grace window.
6. **expired**: Unreserved quantity whose listing `expired_at` in range.
7. **unfulfilled**: Leftover released after verification or expiry.
8. **completed_pickups**: Pickups `COLLECTED` or `VERIFIED` in range.
9. **avg_time_to_collection_minutes**: Mean of `(collected_at - reservation.created_at)` over `COLLECTED` or `VERIFIED` reservations in range; null if none.
10. **meals_estimate**: Only when `MEALS_PER_UNIT_<UNIT>` is configured. Includes factor, assumption text, and `"estimate": true`. Never mixed into verified figures. Otherwise `"not configured"`.

## Rules & Limitations
- **Per-Unit Separation**: Never sum across units (e.g., kilograms and portions are reported in separate rows).
- **Recorded Events Only**: Metrics reflect database records of actual confirmed and verified handovers.
- **Tenant Scope**: Donors see their own listings, recipients their own reservations, ADMIN sees all with optional organization filters.

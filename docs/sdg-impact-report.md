# FoodBridge SDG Impact Report & Metric Definitions

## SDG Alignment
- **SDG 2 — Zero Hunger**: Improves timely visibility and traceable redistribution of safe surplus food to verified community kitchens and NGOs.
- **SDG 12 — Responsible Consumption and Production**: Reduces avoidable food disposal near closing windows through expiry-aware prioritization and auditable handover verification.

## Measurement Rules & Definitions
- **Listed**: Sum of `quantity` for listings whose `published_at` falls in the selected date range.
- **Reserved**: Sum of `requested_qty` for active (non-cancelled, non-expired) reservations created in range.
- **Verified Redistributed (Official Impact)**: Sum of `verified_qty` for reservations in `VERIFIED` status where both donor and recipient confirmed matching quantities (`MATCHED`).
- **Disputed**: Reservations in `DISPUTED` status due to mismatched handover quantities; excluded from verified redistribution.
- **Expired**: Unreserved quantity of listings marked `EXPIRED` at deadline.
- **Estimated Meals**: Omitted unless explicit `foodbridge.impact.meals-per-unit` factors are configured; always labelled as an estimate and never reported as verified impact.

## Limitations
- Platform metrics measure recorded redistribution events only and do not independently claim downstream nutritional or environmental outcomes without external audit.
- Food safety remains the responsibility of donors (accurate preparation/storage/allergen disclosures) and recipients (physical inspection at collection).

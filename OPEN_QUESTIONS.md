---
name: open-questions
description: Open questions and defaults applied for FoodBridge backend
---

## Open Questions and Applied Defaults

| # | Question | Default Applied | ADR Reference |
|---|----------|----------------|---------------|
| 1 | No ADMIN role, yet organizations must be "verified" | Add ADMIN role. Registration creates PENDING org. Admin approves/rejects/suspends. | 0004-registration-and-approval.md |
| 2 | Single listing status flow vs. multiple reservations | Keep spec status names. Listing status = DRAFT/AVAILABLE/CANCELLED/EXPIRED. Remaining quantity is derived. Reservation and pickup carry their own lifecycles. | 0002-state-model.md |
| 3 | No reservation hold or timeout | Configurable hold window (default 24h without a confirmed slot). Expiry releases quantity. | 0001-locking-strategy.md |
| 4 | Partial reservation and partial collection | Unused reserved quantity released back to remaining if listing still open. Otherwise counted as unfulfilled in reports. | 0004-registration-and-approval.md (as ADR) |
| 5 | "Critical changes require recipient acknowledgement" has no workflow | ListingChangeRequest entity with PENDING/ACKNOWLEDGED/REJECTED/WITHDRAWN states. Critical fields: quantity reduction below reserved, deadline, allergens, pickup location. | 0008-idempotency.md (as ADR) |
| 6 | Who assigns volunteers? | Donor or recipient org member assigns an ACTIVE volunteer. Admin can also assign. | N/A - default applied |
| 7 | Recipient confirmation code: who generates it and when? | Generated when the pickup is CONFIRMED and returned only to the recipient account. Stored as HMAC hash. Verified in constant time. 5 attempts, then manual review. | 0007-confirmation-code.md |
| 8 | Verification timeout | Never auto-verify. After configurable window (default 48h) the pickup is flagged "verification overdue" and shown separately in reports. | N/A - default applied |
| 9 | Discrepancy resolution is undefined | Mismatch with a note moves the reservation to DISPUTED. Verified quantity is 0 until an admin resolves it with a recorded quantity and note. | N/A - default applied |
| 10 | 409 vs. 422 is ambiguous | Explicit mapping table (see ERROR MODEL section). 409 = state or quantity conflict. 422 = business-rule violation. | N/A - default applied |
| 11 | 403 vs. 404 for cross-tenant access | Cross-tenant reads return 404. Role violations on a visible object return 403. Document and test both. | 0003-403-vs-404.md |
| 12 | Self-selected role at registration | Role is server-assigned by registration type. Org approval gates all trust actions. | N/A - default applied |
| 13 | Query-string artifacts in the PDF | Canonical params: page, size, from, to. | N/A - default applied |
| 14 | Mixed units (kg, portions, litres) | Aggregate per unit. Never sum across units. | N/A - default applied |
| 15 | "Average time-to-collection" undefined | Define: mean of (collected_at − reservation.created_at) over COLLECTED or VERIFIED reservations. Document it. | 0006-metric-definitions.md |
| 16 | Report date-filter basis undefined | Listed by listing.created_at. Verified by verified_at. Expired by expired_at. Document per metric. | 0006-metric-definitions.md |
| 17 | "Mandatory safety fields" not enumerated | Enumerate them. Allergens need three-state model: DECLARED_LIST, NONE_DECLARED, UNKNOWN. UNKNOWN is never shown as safe. | N/A - default applied |
| 18 | Donor responsibility for food information | Store a donor attestation (user, timestamp, text version) on publish. | N/A - default applied |
| 19 | Exact pickup address exposure | Show area or postcode to recipients before reservation. Reveal full address only after reservation. | N/A - default applied |
| 20 | Photo uploads | Magic-byte validation, EXIF stripping, UUID storage keys, 5 MB cap, authorized download only. | N/A - default applied |
| 21 | Urgent-alert eligibility | Eligible = APPROVED recipient org, matching service area and category. Deduplicated by key. | N/A - default applied |
| 22 | Meal conversion factor not given | Configurable factor, default unset. Report shows "not configured" until set. Never stored as verified metric. | 0006-metric-definitions.md |
| 23 | Frontend needs endpoints not in API table | Add /api/auth/me, /api/pickups/assigned, /api/notifications, /api/organizations/me, and similar. | N/A - default applied |
| 24 | Time zones | Store UTC DATETIME(6). Inject Clock. Convert at presentation layer. | N/A - default applied |
| 25 | Multiple backend instances running expiry job | ShedLock, plus idempotent transitions. | N/A - default applied |

### Resolution Strategy
- Questions marked "N/A - default applied" have defaults recorded in ADRs and will be implemented per those decisions.
- Questions requiring further discussion will be raised as issues before proceeding.
- All defaults prioritize data integrity, security, and spec compliance over convenience.

### Priority Order for Resolution (before Phase 2)
1. Concurrency strategy for reservations (I1, I2 invariants)
2. Two-party verification workflow (codes, mismatches, disputes)
3. Organization verification and admin approval flow
4. Expiry scheduler and notification deduplication
5. Report metric definitions and limitations
# FoodBridge Project Context

## Current Environment
- **Backend**: Java 25 (`C:\Program Files\Java\jdk-25.0.5.1`), Spring Boot 3.5.16, Maven 3.9.11 (`mvnw.cmd`), Lombok 1.18.48.
- **Database**: MySQL 8.0.46 (`foodbridge` and `foodbridge_test` initialized in scratch `mysql-data` on port `13306`), Flyway migrations `V1`–`V10`.
- **Frontend**: React 18 + Vite 6 + React Router 6 + Axios + Recharts + Leaflet in `frontend/` using a Forest Green / Cream / Terracotta design system.

## Completed Phases (0–9)
1. **Core Platform & Security**: JWT auth + refresh rotation + 5-attempt lockout, 3 user-facing roles (`DONOR`, `RECIPIENT`, `VOLUNTEER`), organization compliance verification, expiry-aware listings, atomic partial reservations (`SELECT ... FOR UPDATE` + `Idempotency-Key`), two-party handover verification + multipart evidence, ShedLock expiry scheduler, transactional outbox notifications, and CSV impact reports.
2. **Phase 1 — Volunteer Sourcing, Requests, Ratings & Hunger Map**: Volunteer identity codes, business discovery, sourcing visits, direct/open food requests, cross-region escalation, ratings, and Leaflet hunger map.
3. **Phase 2 — Demand-Aware Distribution, Availability & Donation Splitting**: Receiving windows (including overnight), volunteer shifts, unmet demand tracking without double-subtraction, and non-binding partial-allocation recommendations.
4. **Phase 3 — Event Food Rescue**: Event registration, explainable surplus estimator, tentative rescue planning, actual surplus confirmation, and linked listing publication.
5. **Phase 4 — Community Kitchen Bridge (NightBridge)**: Kitchen capabilities, incoming night rescue receipts, safety inspections (immediate distribution / temporary storage / rejected), traceable food batches, NGO partnerships, and onward transfers without double-counting.
6. **Phase 5 — Smart Restaurant Discovery**: Recipient-only demand shortfall scoring (`50%` shortfall, `30%` proximity, `20%` time-to-closing), consent-gated contacts, and informational-only safeguards.
7. **Phase 6 — Rescue Feasibility Engine & Smart Route Optimization**: Configurable planning margins (`FEASIBLE`, `AT_RISK`, `INFEASIBLE`, `INSUFFICIENT_DATA`) and volunteer-only pickup-before-delivery route optimizer with Leaflet map.
8. **Phase 7 — Backup Volunteer Rescue & Digital Food Passport**: Atomic backup queue claiming (`409` on race), post-collection custody transfer enforcement, opaque Food Passport references, and zero-dependency SVG QR generation without exposing private addresses or handover codes.
9. **Phase 8 — Waste Diversion Network**: Composting/biogas/organic collection facility filtering, waste-category compatibility checks (`422` on mismatch), and donor diversion history strictly excluded from human redistribution metrics.
10. **Phase 9 — Documentation & Verification**: Updated `README.md` (with `V1`–`V10` Mermaid ER diagram) and `PROJECT_CONTEXT.md`.

## Verification Status
- **Backend Integration Tests**: `18/18` passing against live MySQL 8.0.46 (`JwtStartupValidatorTest`, `AuthAndOrganizationIntegrationTest`, `FoodBridgeWorkflowIntegrationTest`, `ReservationConcurrencyAndExpiryIntegrationTest`, and `Phase1`–`Phase8` integration test suites).
- **Frontend Production Build**: `npm.cmd run build` passes cleanly (`537` modules transformed into `frontend/dist/`).

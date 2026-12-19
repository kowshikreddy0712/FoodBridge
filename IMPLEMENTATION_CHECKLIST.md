# FoodBridge implementation checklist

## Already implemented

- [x] React and React Router dark-themed application shell
- [x] JWT login, registration, profile, logout, and role-aware routing
- [x] Spring Security authentication and method-level role authorization
- [x] Donor, recipient, volunteer, and public-facing workspaces
- [x] Approved-recipient and approved-donor organization enforcement
- [x] Atomic food listing and reservation quantity handling
- [x] Organization verification workflow
- [x] Hunger map, impact reporting, notifications, and audit event support
- [x] Admin dashboard for platform statistics, organization verification, user management, and audit events
- [x] Flyway MySQL schema and Testcontainers backend tests

## Completed in this implementation pass

- [x] Real recipient reservation API with recipient approval and quantity validation
- [x] Pessimistic listing locks to prevent concurrent over-reservation
- [x] 30-minute reservation holds and reservation audit events
- [x] Admin statistics API
- [x] Admin user search, role filtering, and enable/disable controls
- [x] Admin organization approval and rejection controls
- [x] Expanded registration form with phone, address, organization details, and password confirmation
- [x] Admin role route and navigation

## Remaining integration work

- [ ] Persist real pickup records and volunteer assignments instead of demo route records
- [ ] Generate and validate per-handover confirmation codes
- [ ] Persist two-party handover evidence and quantity reconciliation
- [ ] Persist food feedback through a dedicated API
- [ ] Add admin APIs for all reservations, listings, and reports
- [ ] Add end-to-end Playwright coverage for role workflows

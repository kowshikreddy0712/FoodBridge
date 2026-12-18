---
name: traceability
description: Requirement traceability matrix
---
# FoodBridge Requirement Traceability Matrix

| Requirement ID | Specification Section | Endpoint / Module | Service Method | Test Evidence |
|----------------|----------------------|-------------------|----------------|---------------|
| REQ-AUTH-01 | C. REST API / Auth | `POST /api/auth/register` | `AuthService.register` | AuthorizationIT, NegativeValidationIT |
| REQ-AUTH-02 | C. REST API / Auth | `POST /api/auth/login` | `AuthService.login` | AuthorizationIT |
| REQ-AUTH-03 | C. REST API / Auth | `GET /api/auth/me` | `AuthService.getProfile` | AuthorizationIT |
| REQ-ORG-01 | C. REST API / Orgs | `POST /api/organizations` | `OrganizationService.register` | AuthorizationIT |
| REQ-ORG-02 | C. REST API / Orgs | `PATCH /api/admin/organizations/{id}/verification` | `OrganizationService.verifyOrganization` | AuthorizationIT |
| REQ-LIST-01 | C. REST API / Listings | `POST /api/listings` | `FoodListingService.create` | PositiveWorkflowIT, ListingValidationTest |
| REQ-LIST-02 | C. REST API / Listings | `GET /api/listings` | `FoodListingService.search` | ReportingIT, NegativeValidationIT |
| REQ-LIST-03 | C. REST API / Listings | `GET /api/listings/{id}` | `FoodListingService.getById` | AuthorizationIT |
| REQ-LIST-04 | C. REST API / Listings | `PUT /api/listings/{id}` | `FoodListingService.update` | AuthorizationIT |
| REQ-RES-01 | C. REST API / Reservations | `POST /api/listings/{id}/reservations` | `ReservationService.reserve` | ConcurrencyIT, PositiveWorkflowIT |
| REQ-RES-02 | C. REST API / Reservations | `POST /api/reservations/{id}/cancel` | `ReservationService.cancel` | PositiveWorkflowIT |
| REQ-PICK-01 | C. REST API / Pickups | `POST /api/pickups/{id}/confirm-collection` | `PickupService.confirmCollection` | PositiveWorkflowIT |
| REQ-PICK-02 | C. REST API / Pickups | `POST /api/pickups/{id}/volunteer` | `PickupService.assignVolunteer` | PolicyTest |
| REQ-VER-01 | C. REST API / Verification | `POST /api/pickups/{id}/verify` | `VerificationService.verify` | VerificationIT |
| REQ-REP-01 | C. REST API / Reports | `GET /api/reports/impact` | `ReportService.getImpactReport` | ReportingIT, ReportCalculatorTest |
| REQ-SCHED-01 | F. Expiry & Scheduler | `@Scheduled` job | `ExpiryScheduler.processExpiries` | ExpirySchedulerIT |
| REQ-NOTIF-01 | F. Notifications | Outbox dispatcher | `NotificationDispatcher.dispatch` | ExpirySchedulerIT |

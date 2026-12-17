# Traceability skeleton

| Requirement | Endpoint | Service | Test |
|---|---|---|---|
| I1-I2 capacity invariant | `POST /api/listings/{id}/reservations` | ReservationService | ConcurrencyIT |
| I3 publication/reservation deadlines | listing and reservation use cases | ListingPolicy, ReservationPolicy | ListingValidationTest |
| I4 state transitions | state-specific use cases | State machines | StateMachineTest |
| I5 tenant isolation | tenant-scoped endpoints | Policy classes | AuthorizationIT |
| I6 mass assignment | writable DTOs | Mappers | AuthorizationIT |
| I7 verified-only metrics | impact report | ReportCalculator | ReportCalculatorTest |
| I8 domain events | every state transition | DomainEventWriter | PositiveWorkflowIT |
| I9 notification outbox | state-triggered notifications | OutboxWriter | ExpirySchedulerIT |
| I10 secret startup | application startup | JwtStartupValidator | context test |

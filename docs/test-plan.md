# FoodBridge Test Plan & Execution Evidence

## Test Categories Covered
1. **Security & Startup Validation (`JwtStartupValidatorTest`)**:
   - Rejects missing/short `JWT_SECRET`; accepts 256-bit+ secret.
2. **Authentication, RBAC & Organization Verification (`AuthAndOrganizationIntegrationTest`)**:
   - Blocks self-registration as `ADMIN` (`403`).
   - Enforces unique email (`409`), JWT auth on `/api/auth/me` (`401`/`200`), refresh token rotation, cross-tenant organization `404`, admin-only organization verification (`403`/`200`), and brute-force lockout after 5 failed logins (`423`).
3. **End-to-End Workflow, Discrepancy & Evidence (`FoodBridgeWorkflowIntegrationTest`)**:
   - Blocks unapproved donor listing creation (`403`).
   - Rejects past-expiry / missing safety fields (`422`).
   - Tests full flow: approve -> publish -> allergen-filtered search -> reserve -> propose/confirm slot -> assign volunteer -> confirm collection -> upload PNG evidence -> two-party verification -> impact report (`verifiedQty = 12`) & CSV export.
   - Tests discrepancy workflow: mismatched quantities require `discrepancyNote` (`422`), record `DISPUTED` without counting toward `verifiedQty`, and enforce 5-attempt confirmation code lockout.
4. **Concurrency, Idempotency & Expiry (`ReservationConcurrencyAndExpiryIntegrationTest`)**:
   - Two threads race for 6 KG each on a 10 KG listing: exactly 1 succeeds (`201`) and 1 fails (`409`); `reservedQty` remains `6.000`.
   - `Idempotency-Key` replay returns original `201`; payload mismatch returns `409`.
   - `ExpiryScheduler.processExpirations()` marks past-deadline listings `EXPIRED` and deduplicates outbox alerts.

## Latest Execution Result
- **Command**: `.\mvnw.cmd -o test "-Dtest=JwtStartupValidatorTest,AuthAndOrganizationIntegrationTest,FoodBridgeWorkflowIntegrationTest,ReservationConcurrencyAndExpiryIntegrationTest"`
- **Database**: MySQL 8.0.46 (`127.0.0.1:13306`, `foodbridge_test`)
- **Result**: `Tests run: 8, Failures: 0, Errors: 0, Skipped: 0` (BUILD SUCCESS).

---
name: 0007-confirmation-code
description: Confirmation code design for two-party verification
---
# ADR 0007: Confirmation Code Design for Two-Party Verification

## Status
Accepted

## Context
The FoodBridge verification workflow requires a secure confirmation code that the recipient enters when confirming handover quantities. The code must prevent brute force attacks, ensure constant-time comparison, and have a lockout mechanism after repeated failures.

## Decision
- **Code generation**: 
  - 8+ character alphanumeric string using SecureRandom with unambiguous alphabet (exclude 0, O, 1, I, l).
  - Example: `A7B3dE9f`
  
- **Storage**: 
  - Stored as `HMAC-SHA256` with a server secret (separate from JWT_SECRET).
  - Never stored in plaintext.
  - Associated with the pickup record.

- **Verification process**:
  - Recipient enters code in `POST /api/pickups/{id}/verify` request body.
  - Server compares using `MessageDigest.isEqual()` for constant-time comparison.
  - 5 attempts allowed per pickup.
  - On 5th failed attempt: pickup is flagged "verification overdue" and shown separately in reports; further attempts return 409 or are blocked for admin review.

- **Code lifecycle**:
  - Generated when the pickup is `CONFIRMED`.
  - Returned only to the recipient account in the verification response.
  - Invalid codes (wrong format, wrong length) return 400; wrong value returns 409 or 422 depending on context.

- **Admin override**: 
  - After 5 failures, admin can resolve via `POST /api/admin/discrepancies/{verificationId}/resolve` with recorded quantity and note.
  - Bypasses the confirmation code requirement.

## Rationale
- HMAC-SHA256 provides strong cryptographic security while allowing server-side verification.
- Constant-time comparison prevents timing attacks.
- 5-attempt limit balances UX (recipients may mistype) with security (brute force prevention).
- Returning the code only to the recipient ensures the donor cannot impersonate the recipient.

## Consequences
- **Pros**: Cryptographically secure; prevents brute force; constant-time comparison eliminates timing attacks; clear lockout threshold; admin override path for edge cases.
- **Cons**: Adds complexity to the verification flow; requires secure storage of HMAC key; 5 attempts may not be enough for all users (but is a security decision).

## Related Invariants
- I7: Only VERIFIED quantities count toward redistribution metrics (verification is the gate)
- I8: Every state transition writes immutable domain_events row (code generation recorded)

## ADR Location
`docs/adr/0007-confirmation-code.md`

## Default Choices Applied (from OPEN_QUESTIONS.md)
- Question 7: Generated when pickup is CONFIRMED; returned only to recipient account; stored as HMAC hash; verified with MessageDigest.isEqual; 5 attempts then pickup locked for admin review.
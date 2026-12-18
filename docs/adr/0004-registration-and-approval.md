---
name: 0004-registration-and-approval
description: Organization registration and admin approval workflow
---
# ADR 0004: Organization Registration and Admin Approval Workflow

## Status
Accepted

## Context
The FoodBridge platform requires a trust layer between self-registration and trusted operations. Organizations must be verified before they can publish listings or make reservations. The specification mentions organization verification but does not define the ADMIN workflow.

## Decision
- **Registration flow**: 
  - Public `POST /api/auth/register` creates a user with role based on registration type (DONOR or RECIPIENT).
  - New organizations start with status `PENDING`.
  - Organizations cannot perform trust actions (publish listings, make reservations) until `APPROVED`.
  
- **Admin approval workflow**:
  - `PATCH /api/admin/organizations/{id}/verification` with body `{ "status": "APPROVED" | "REJECTED" | "SUSPENDED" }`
  - Admin can approve, reject, or suspend organizations.
  - Suspended organizations can be reactivated: `SUSPENDED -> APPROVED`.
  - Rejected organizations must re-register.

- **Role assignment**:
  - Role (DONOR/RECIPIENT) is assigned at registration based on organization type selected.
  - Users cannot self-assign elevated roles; admin approval gates all trust actions.

- **Organizational trust boundaries**:
  - Only APPROVED organizations can publish AVAILABLE listings.
  - Only APPROVED organizations can receive reservations.
  - DONOR_ORG listings are visible only to APPROVED RECIPIENT_ORG members.
  - RECIPIENT_ORG reservations are only valid for APPROVED donor listings.

## Rationale
- Prevents malicious actors from immediately publishing fake listings or reserving food after a simple registration.
- The approval workflow creates an audit trail and allows the client to validate organization legitimacy.
- Three-state lifecycle (PENDING/APPROVED/SUSPENDED) provides flexibility for re-verification without forced re-registration in all cases.

## Consequences
- **Pros**: Strong trust boundary; audit trail for organization approvals; flexible suspension/reactivation; prevents unauthorized operations post-registration.
- **Cons**: Adds latency to the onboarding flow (must wait for admin approval); requires admin presence for new org onboarding.

## Related Invariants
- I5: Tenant scoping filtered by authenticated principal + membership
- I6: Mass-assignment safety on all org-related endpoints

## ADR Location
`docs/adr/0004-registration-and-approval.md`

## Default Choices Applied (from OPEN_QUESTIONS.md)
- Question 1: Added ADMIN role. Registration creates PENDING org. Admin approves/rejects/suspends.
- Question 12: Role is server-assigned by registration type. Org approval gates all trust actions.
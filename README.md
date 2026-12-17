# FoodBridge Backend

Spring Boot backend for FoodBridge.

## Prerequisites

- Java 25
- Maven 3.9+
- Docker or Docker Desktop for MySQL/Testcontainers

## Configuration

Copy `.env.example` to `.env` and replace the placeholders. `JWT_SECRET` is mandatory and must contain at least 32 bytes.

## Run locally

```powershell
docker compose up -d mysql
mvn spring-boot:run
```

Swagger UI: `http://localhost:8080/swagger-ui.html`
Health: `http://localhost:8080/actuator/health`

## Test

```powershell
mvn verify
```


BACKEND
--------
Here is a detailed, architectural walkthrough of the FoodBridge backend built in this project.

The backend is engineered as a robust, secure, production-grade Spring Boot 3 / Java 21 REST API designed to handle multi-tenant surplus food rescue operations with strict concurrency safety, immutable audit trails, and data-integrity guarantees.

1. Architectural Overview & Layering
The codebase follows a strict Clean Architecture / Layered pattern with clear separation of concerns across packages:

src/main/java/com/foodbridge/common/ — Cross-cutting concerns: security filters, global exception translation (RFC 7807), clock abstraction, correlation IDs, and pagination responses.
src/main/java/com/foodbridge/auth/ — User management, credentials, JWT token generation, and authentication endpoints.
src/main/java/com/foodbridge/organization/ — Organization profiles (Donors vs. Recipients), verification lifecycles (PENDING → APPROVED), and membership management.
src/main/java/com/foodbridge/listing/ — Surplus food listing management, publication rules, allergen classification, and search/filtering.
src/main/java/com/foodbridge/reservation/ — Reservation state machine and quantity allocation.
src/main/java/com/foodbridge/notification/ — Asynchronous notifications and immutable audit logging.
Key Architectural Rules Enforced:
Thin Controllers: Controllers validate requests, map DTOs to commands, call service methods, and return response DTOs. They contain zero business logic.
Transactional Services: All business transactions, invariant checks, and domain events reside exclusively in service classes (@Transactional). Controllers are never annotated with @Transactional.
No Entity Leakage: JPA entities are never returned directly from controllers; explicit response DTO records are used.
Clock Injection: Time is injected via a Spring-managed Clock bean (ClockConfig.java), allowing deterministic time travel in tests.
2. Security & Authentication Layer
Security is built on stateless JWT authentication combined with Spring Security 6.

Startup Guard (JwtStartupValidator.java): The application fails fast at startup if JWT_SECRET is missing or shorter than 256 bits (Invariant I10), preventing insecure default secrets in production.
Token Handling (JwtService.java): Issues access tokens (short-lived, containing user ID, role, and organization ID) and rotating refresh tokens.
Filter Chain (JwtAuthFilter.java): Intercepts requests, validates Bearer tokens, and populates the security context with a custom UserPrincipal.
Authorization: Combines method-level security (@PreAuthorize) with data-scoped tenant validation ensuring users can only access or modify records belonging to their verified organization (preventing BOLA / OWASP API Top 10 vulnerabilities).
3. Database Schema & Data Integrity
The database schema is managed via Flyway migrations (V1__foundation_schema.sql).

Normalized Relational Model: Separate tables for users, organizations, organization_members, food_listings, reservations, pickups, donation_verifications, notifications, audit_events, and refresh_tokens.
Database-Level Invariants:
CHECK (quantity > 0) and CHECK (reserved_qty >= 0 AND reserved_qty <= quantity) guarantees that over-reservation is structurally impossible at the database level (Invariant I1).
Foreign key constraints maintain relational integrity across organization memberships and item reservations.
Optimized indexes on (status, expiry_at), (donor_org_id, status), and (pickup_area, category, status) ensure high-performance search queries.
4. Core Modules & Workflows
A. Authentication & Users (auth/)
Handles registration (POST /api/auth/register), login, token refresh, and logout.
Users are assigned roles: ADMIN, DONOR, RECIPIENT, or VOLUNTEER. Passwords are hashed using BCrypt (strength 12).
B. Organizations & Verification (organization/)
Organizations represent either DONOR_ORG (restaurants, supermarkets, caterers) or RECIPIENT_ORG (NGOs, community kitchens).
New organization registrations start in PENDING status. An ADMIN must approve them (APPROVED) before they can publish listings or make reservations, establishing trust and preventing self-verification.
C. Surplus Food Listings (listing/)
Donors create listings with title, category, quantity, unit (KG, PORTIONS, L, etc.), preparation time, expiry deadline (expiryAt), and storage notes.
Allergen Safety Model: Allergens use a three-state model (DECLARED, NONE_DECLARED, UNKNOWN). UNKNOWN items are strictly flagged and excluded when recipients filter by allergen constraints.
Search & Filtering: Supports server-side pagination and filtering by status, category, area, quantity, and expiry date, sorted ascending by expiry time (expiry-aware prioritization).
D. Reservations & Concurrency (reservation/)
Recipients reserve quantities from available listings.
Concurrency Control: Designed with pessimistic write locking (SELECT ... FOR UPDATE) on the listing row and conditional database updates (quantity - reserved_qty >= requested_qty) to prevent race conditions when multiple recipients attempt to claim the final units simultaneously (Invariant I1 & I2).
E. Audit & Notifications (notification/)
Audit Logging (AuditService.java): Records immutable audit events for every critical state change (listing creation, publication, cancellation, updates).
Notifications: System alerts are dispatched for critical events (listing expiry, reservation updates, pickup confirmations).
5. Error Model & API Design
RFC 7807 Problem Details (ProblemDetailControllerAdvice.java): All errors (validation failures, 400 Bad Request, 401 Unauthorized, 403 Forbidden, 404 Not Found, 409 Conflict, 422 Unprocessable Entity) return a standardized JSON problem detail structure containing machine-readable error codes, trace IDs, and field-level validation error arrays.
Pagination Envelope (PageResponse.java): All list endpoints return a consistent pagination envelope (content, page, size, totalElements, totalPages, sort).
6. Testing & Quality Assurance
Unit Testing: Validates security startup guards (JwtStartupValidatorTest.java).
Integration Testing: Configured with Spring Boot Test and Testcontainers MySQL to test real database interactions, Flyway migrations, and JPA repository queries.
This backend provides a solid, enterprise-ready foundation for the FoodBridge platform, ensuring security, data integrity, and high performance.
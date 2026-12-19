# FoodBridge — Intelligent Food Rescue & Redistribution Platform

**Tagline:** Turn surplus food into timely, traceable community support.  
**Domain:** Food security · Food waste reduction · Intelligent rescue logistics (SDG 2, SDG 12, SDG 13, SDG 17)

FoodBridge connects verified food **Donors** (restaurants, supermarkets, caterers, event organizers), **Recipients** (NGOs, community kitchens, food banks, night shelters), and **Volunteers** through an availability-aware, demand-driven rescue workflow featuring two-party handover verification, Digital Food Passports, and circular waste diversion.

---

## Architecture & Schema (V1–V12)

```mermaid
flowchart LR
  React["React 18 + Vite + Leaflet"] -->|REST + JWT| Security["Spring Security + JWT Filter"]
  Security --> Controllers["REST Controllers + Bean Validation"]
  Controllers --> Services["Domain Services + Feasibility Engine + Pessimistic Locking"]
  Services --> JPA["Spring Data JPA + Flyway V1-V12"]
  JPA --> MySQL[("MySQL 8.0")]
  Services --> Outbox["Transactional Outbox + ShedLock Scheduler"]
```

### Entity-Relationship Diagram (V1–V12)

```mermaid
erDiagram
  users ||--o{ organization_members : belongs
  organizations ||--o{ organization_members : has
  users ||--o| volunteer_profiles : has
  organizations ||--o{ food_listings : publishes
  food_listings ||--o{ listing_allergens : declares
  food_listings ||--o{ reservations : receives
  organizations ||--o{ reservations : reserves
  reservations ||--o| pickups : schedules
  pickups ||--o| donation_verifications : verifies
  pickups ||--o{ pickup_assignment_history : logs
  pickups ||--o{ custody_transfers : transfers
  organizations ||--o{ food_requests : requests
  food_requests ||--o{ food_request_offers : receives
  organizations ||--o{ events : hosts
  events ||--o{ event_rescue_plans : plans
  organizations ||--o{ organization_receiving_windows : configures
  organizations ||--o| kitchen_capabilities : maintains
  kitchen_capabilities ||--o{ food_batches : stores
  food_batches ||--o{ food_inspections : inspects
  organizations ||--o{ restaurant_order_stats : tracks
  users ||--o{ volunteer_shifts : schedules
  users ||--o{ route_plans : optimizes
  route_plans ||--o{ route_stops : orders
  waste_recovery_facilities ||--o{ waste_diversion_records : receives
  organizations ||--o{ waste_diversion_records : diverts
  organizations ||--o| ngo_feedback : submits
  users ||--o{ ngo_feedback : authors
```

- **Backend**: Java 25, Spring Boot 3.5.16, Spring Web, Spring Data JPA, Spring Security (JWT + BCrypt), Flyway (`V1`–`V12`), ShedLock, SpringDoc OpenAPI.
- **Database**: MySQL 8.0.46.
- **Frontend**: React 18, Vite 6, React Router 6, Axios, Recharts, Leaflet/OpenStreetMap, custom Harvest design system.

---

## Prerequisites & Local Run (Windows PowerShell)

- Java 25 (`JDK 25`)
- Node.js 20+ & npm
- MySQL 8.0 (default dev/test port `13306` or `3306`)

### 1. Start Backend (Dev Profile + Seed Data)
```powershell
$env:MYSQL_PORT = "13306"
$env:JWT_SECRET = "foodbridge-local-dev-jwt-secret-key-32bytes"
$env:SPRING_PROFILES_ACTIVE = "dev"
.\mvnw.cmd spring-boot:run
```
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Health: `http://localhost:8080/actuator/health`

### 2. Start Frontend
```powershell
cd frontend
npm.cmd install
npm.cmd run dev
```
- App URL: `http://localhost:5173`

---

## User Roles & Organization Verification

FoodBridge exposes **three public user roles**: `DONOR`, `RECIPIENT`, and `VOLUNTEER` (no Admin UI).
- Development demo accounts are seeded with `APPROVED` status; newly registered organizations start as `PENDING` and can complete compliance attestation via `POST /api/organizations/me/verify` in development mode.
- **Production Note**: Production organization verification requires an external trusted KYB/regulatory approval workflow before enabling unassisted `APPROVED` status.

### Demo Credentials (`dev` profile)

| Role | Email | Password | Organization Status |
|---|---|---|---|
| Donor | `donor@foodbridge.local` | `Donor123!` | `APPROVED` (Green Harvest Bistro) |
| Donor (Pending) | `freshmart@foodbridge.local` | `Donor123!` | `PENDING` (FreshMart Superstore) |
| Recipient | `recipient@foodbridge.local` | `Recipient123!` | `APPROVED` (Hope Community Kitchen) |
| Recipient | `shelter@foodbridge.local` | `Recipient123!` | `APPROVED` (City Night Shelter) |
| Volunteer | `volunteer@foodbridge.local` | `Volunteer123!` | Active Volunteer |

---

## Implemented Modules & Key Endpoints

- **Core Rescue & Verification**: `/api/auth/**`, `/api/organizations/me/verify`, `/api/listings/**`, `/api/listings/{id}/reservations` (pessimistic lock + `Idempotency-Key`), `/api/reservations/{id}/pickup-slot`, `/api/pickups/{id}/confirm-collection`, `/api/pickups/{id}/verification`, `/api/reports/impact`, `/api/reports/impact/export`
- **Volunteer Sourcing & Hunger Map**: `/api/volunteers/me/identity-card`, `/api/sourcing/visits`, `/api/need-reports`, `/api/ratings`
- **Demand-Aware Requests & Allocation**: `/api/requests/**`, `/api/listings/{id}/allocation-recommendations`, `/api/organizations/me/availability`, `/api/volunteers/me/shifts`
- **Event Food Rescue**: `/api/events/**` (`confirm-surplus`, `publish-listing`, tentative rescue plans)
- **Community Kitchen Bridge (NightBridge)**: `/api/kitchens/available`, `/api/kitchens/me/dashboard`, `/api/kitchens/me/capabilities`, `/api/kitchens/me/inventory`, `/api/kitchens/me/inspections`, `/api/kitchens/me/transfers`
- **Smart Restaurant Discovery (Recipient-only)**: `/api/discovery/restaurants`, `/api/discovery/restaurants/{id}` (demand shortfall scoring, consent-gated contacts, informational-only)
- **Rescue Feasibility & Smart Route Optimization**: `/api/rescue/feasibility`, `/api/volunteers/me/routes/optimize` (pickup-before-delivery, deadline checks, OSRM / straight-line fallback)
- **Backup Volunteer Rescue & Digital Food Passport**: `/api/pickups/backup-opportunities`, `/api/pickups/{id}/cancel-assignment`, `/api/pickups/{id}/claim-backup`, `/api/pickups/{id}/custody-transfer`, `/api/listings/{id}/passport`, `/api/food-passports/{reference}`, `/api/food-passports/{reference}/qr`
- **Waste Diversion Network**: `/api/waste-facilities`, `/api/waste-diversions`, `/api/waste-diversions/me` (tracked separately from human food redistribution)
- **NGO Feedback & Homepage Testimonials**: `POST /api/feedback`, `GET/PUT/DELETE /api/feedback/me` (approved NGO recipients, one record per organization, editable and removable), `GET /api/feedback/public` (public paginated testimonials from approved consenting NGOs; `V12__ngo_feedback.sql`)

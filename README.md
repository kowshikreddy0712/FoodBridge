# FoodBridge — Food Redistribution & Surplus Platform

FoodBridge connects surplus-food donors with verified recipient organizations through searchable listings with dish and place imagery, concurrent atomic reservations, volunteer-assisted pickups, two-party handover verification, and auditable SDG impact reporting.

---

## 🏗️ Three-Tier Project Code Structure

FoodBridge is structured into three distinct, decoupled tiers for maximum clarity, maintainability, and clean separation of concerns:

```text
FoodBridge/
├── src/main/resources/db/migration/     # 🗄️ 1. DATABASE TIER (Flyway SQL Migrations)
├── src/main/java/com/foodbridge/        # ⚙️ 2. BACKEND TIER (Spring Boot 3 / Java 21)
└── frontend/src/                        # 🎨 3. FRONTEND TIER (React 18 / Vite / Tailwind)
```

---

### 🗄️ 1. Database Tier (`src/main/resources/db/migration/`)
Managed via Flyway migrations running on MySQL 8.0 with strict referential integrity, check constraints, and performance indexes:
- [V1__foundation_schema.sql](src/main/resources/db/migration/V1__foundation_schema.sql) — Core tables (`organizations`, `users`, `food_listings`, `reservations`, `pickups`, `handover_verifications`, `verification_evidence`, `notifications`, `audit_events`).
- [V2__food_feedback.sql](src/main/resources/db/migration/V2__food_feedback.sql) — Rating and feedback tracking for surplus redistribution quality.
- [V3__daily_food_need_reporting.sql](src/main/resources/db/migration/V3__daily_food_need_reporting.sql) — District-level food need reporting and supply tracking.
- [V4__add_images_and_rich_seed.sql](src/main/resources/db/migration/V4__add_images_and_rich_seed.sql) — Adds `image_url` columns to organizations and food listings for rich dish & place visuals.

---

### ⚙️ 2. Backend Tier (`src/main/java/com/foodbridge/`)
Modular Spring Boot 3 & Java 21 domain-driven package layout:
- **`auth/`** — JWT token generation, authentication filter (`JwtAuthFilter`), user roles (`ADMIN`, `DONOR`, `RECIPIENT`, `VOLUNTEER`), and login/register endpoints.
- **`organization/`** — Donor and recipient organization management, verification status workflows (`PENDING`, `APPROVED`, `REJECTED`), and profile metadata.
- **`listing/`** — Surplus food listings, categories, units, expiry schedulers, safety attestation, and image URLs (`FoodListing.java`, `FoodListingService.java`, `FoodListingController.java`).
- **`reservation/`** — Atomic surplus food reservations and quantity hold management.
- **`pickup/`** — Volunteer-assisted pickup scheduling, transit tracking, and handover verification.
- **`notification/`** — In-app notifications and audit event recording (`AuditService.java`).
- **`reporting/`** — Hunger map district supply vs. need analytics (`HungerMapService.java`) and sponsor impact reporting.
- **`common/`** — Global security configuration, exception handling (`ApiErrorControllerAdvice.java`), OpenAPI/Swagger setup, and test data initialization (`DataInitializer.java`).

---

### 🎨 3. Frontend Tier (`frontend/src/`)
Responsive React 18 single-page application built with Vite and Tailwind CSS:
- **`components/`** — Navigation bar and shared layout wrappers.
- **`context/`** — Authentication state management (`AuthContext.jsx`).
- **`pages/`** —
  - [Home.jsx](frontend/src/pages/Home.jsx) — Landing dashboard and platform metrics.
  - [DonorDashboard.jsx](frontend/src/pages/DonorDashboard.jsx) — Surplus food inventory creation and management with photo support.
  - [RecipientDiscovery.jsx](frontend/src/pages/RecipientDiscovery.jsx) — Verified surplus catalog with rich dish photo cards and reservation modals.
  - [HungerMap.jsx](frontend/src/pages/HungerMap.jsx) — Andhra Pradesh district food supply vs. need analytics.
  - [VerificationPortal.jsx](frontend/src/pages/VerificationPortal.jsx) — Two-party handover & confirmation code verification.
  - [VolunteerWorkspace.jsx](frontend/src/pages/VolunteerWorkspace.jsx) — Pickup assignment & transit management.
  - [SponsorDashboard.jsx](frontend/src/pages/SponsorDashboard.jsx) — Corporate sponsor & community impact reporting.
  - [CommunityPages.jsx](frontend/src/pages/CommunityPages.jsx) — Community feedback and engagement portal.
- **`services/`** — Configured Axios client with automatic JWT bearer token injection and error handling (`api.js`).

---

## Prerequisites

- **Java 21**
- **Node.js 18+ & npm**
- **Docker Desktop installed** (for running MySQL 8.0; Windows startup launches it if needed)

---

## Getting Started & Running End-to-End

### Step 1: Configure Environment Variables
`npm run dev` creates a gitignored root `.env` with a fresh random JWT secret and local development database defaults if one does not exist. To use your own database settings, copy `.env.example` to `.env` first:
```bash
cp .env.example .env
```
On Windows PowerShell, use `Copy-Item .env.example .env`. Replace the placeholder `JWT_SECRET` with a private random value at least 32 bytes (256 bits), and set the MySQL credentials to match your database. `DB_PASSWORD` is used by the backend; `MYSQL_PASSWORD` is used by Docker Compose and should match it for local development. `JWT_EXPIRY_MINUTES` defaults to 60. Spring Boot and Docker Compose read the same root `.env`; do not commit it. The default local MySQL port is `3307` to avoid conflicting with an existing MySQL installation on `3306`.

### Step 2: Start the complete application
```bash
npm run install:all
npm run dev
```
The root `npm run dev` command starts Docker Desktop on Windows if its engine is stopped, starts MySQL, and waits for its health check before launching Spring Boot and Vite together. The local backend launcher activates the `dev` profile, which loads the demo accounts; the demo initializer is disabled in other profiles. Open `http://localhost:3000`. Press `Ctrl+C` to stop the backend and frontend; the database remains available between runs. Stop it with `npm run db:down`.

### Live demo accounts and automatic activity

The local `dev` profile seeds sample organizations, listings, and prior reservation/pickup history. Sign in with any account below (all use `password123` locally):

| Role | Email |
| --- | --- |
| Admin | `admin@foodbridge.org` |
| Donor | `donor@foodbridge.org` |
| Recipient | `recipient@foodbridge.org` |
| Volunteer | `volunteer@foodbridge.org` |

During local development, FoodBridge automatically creates and advances clearly marked `[DEMO]` orders through reservation, scheduled pickup, transit, collection, and verified delivery. Dashboard data refreshes automatically. The default stage interval is 20 seconds; set `DEMO_FLOW_INTERVAL_MS` in `.env` to change it. Demo seeding and automatic activity run only with the `dev` Spring profile and should not be enabled against production data.

### Running services separately
To start only the database:
```bash
docker compose up -d --wait mysql
```

Run the backend from the repository root:
```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

The API runs on `http://localhost:8080`; Swagger UI is at `http://localhost:8080/swagger-ui.html`. Run the frontend separately with `npm --prefix frontend run dev`.

The backend returns errors as `{timestamp, status, error, message, path, fieldErrors}`. `fieldErrors` contains `{field, message}` entries for request validation failures. Console logs are JSON and include the `X-Correlation-ID` in the MDC fields (generated when the request does not provide one).

---

## Testing

Run backend tests:
```bash
./mvnw test
```
Run frontend tests:
```bash
npm --prefix frontend test
```

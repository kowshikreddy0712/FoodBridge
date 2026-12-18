# FoodBridge — Food Redistribution & Surplus Platform

FoodBridge connects surplus-food donors with verified recipient organizations through searchable listings, concurrent atomic reservations, volunteer-assisted pickups, two-party handover verification, and auditable SDG impact reporting.

---

## Architecture

- **Database**: MySQL 8.0 with Flyway migrations, check constraints, and referential integrity.
- **Backend**: Java 21, Spring Boot 3.3.x, Spring Security 6, JWT stateless authentication, JPA/Hibernate, and RFC 7807 error handling.
- **Frontend**: React 18, Vite, Tailwind CSS, React Router v6, and Axios.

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
On Windows PowerShell, use `Copy-Item .env.example .env`. Replace the placeholder `JWT_SECRET` with a private random value at least 32 bytes (256 bits), and set the MySQL credentials to match your database. Spring Boot and Docker Compose read the same root `.env`; do not commit it. The default local MySQL port is `3307` to avoid conflicting with an existing MySQL installation on `3306`.

### Step 2: Start the complete application
```bash
npm run install:all
npm run dev
```
The root `npm run dev` command starts Docker Desktop on Windows if its engine is stopped, starts MySQL, and waits for its health check before launching Spring Boot and Vite together. Open `http://localhost:3000`. Press `Ctrl+C` to stop the backend and frontend; the database remains available between runs. Stop it with `npm run db:down`.

### Running services separately
To start only the database:
```bash
docker compose up -d --wait mysql
```

Run the backend from the repository root:
```bash
./mvnw spring-boot:run
```
The API runs on `http://localhost:8080`; Swagger UI is at `http://localhost:8080/swagger-ui.html`. Run the frontend separately with `npm --prefix frontend run dev`.

---

## Testing

Run backend tests:
```bash
./mvnw test
```
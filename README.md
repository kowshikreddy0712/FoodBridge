# FoodBridge Backend

Spring Boot backend for FoodBridge.

## Prerequisites

- Java 17 or 21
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

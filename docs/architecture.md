---
name: architecture
description: System architecture diagram - Mermaid
---
# FoodBridge System Architecture

```mermaid
graph TD
    %% Client Layer
    subgraph Client
        UI[React Frontend]
        APIClient[HTTP Client / Axios]
    end

    %% API Layer
    subgraph Spring_Backend[Spring Boot 3.x Backend]
        direction LR
        
        %% Core Infrastructure
        subgraph Infrastructure[Infrastructure Layer]
            direction TB
            JPA[JPA / Hibernate 6]
            Flyway[Flyway Migrations]
            MySQL[(MySQL 8.0 InnoDB)]
            Actuator[Actuator + Micrometer]
            Logback[Logback JSON Encoder]
        end
        
        %% Security Layer
        subgraph Security[Security Layer]
            direction TB
            JwtAuthFilter[JwtAuthFilter]
            SecurityFilter[SecurityFilterChain]
            ProblemDetail[ProblemDetail Advice]
            Bcrypt[BCrypt Password Hashing]
        end
        
        %% Service Layer
        subgraph Services[Service Layer]
            direction TB
            AuthService[Auth Service]
            OrgService[Organization Service]
            ListingService[Listing Service]
            ReservationService[Reservation Service]
            PickupService[Pickup Service]
            VerificationService[Verification Service]
            NotificationService[Notification Service]
            ReportService[Report Service]
        end
        
        %% Repository Layer
        subgraph Repositories[Repository Layer]
            direction TB
            UserRepo[User Repository]
            OrgRepo[Organization Repository]
            ListingRepo[Listing Repository]
            ResRepo[Reservation Repository]
            PickupRepo[Pickup Repository]
            VerifRepo[DonationVerification Repository]
            NotifRepo[Notification Repository]
        end
    end

    %% Relationships
    UI -->|HTTP Requests| APIClient
    APIClient -->|REST JSON| Spring_Backend
    
    %% Security flow
    Spring_Backend --> JwtAuthFilter
    JwtAuthFilter --> SecurityFilter
    SecurityFilter -->|Principal injection| Services
    
    %% Service → Repository
    Services -->|JPA Queries| Repositories
    Repositories -->|SQL + InnoDB| MySQL
    
    %% Flyway migration
    Flyway -->|Schema Apply| MySQL
    
    %% Actuator
    Spring_Backend -->|Health Metrics| Actuator
    
    %% Logging
    Services -->|JSON Logs| Logback
    Logback -->|ElasticSearch/Files| Log Storage
    
    %% Cross-cutting
    Style[Style: stroke:#333, fill:#f9f, stroke-width:2px]:::root
    classDef root fill:#e0e0e0,stroke:#333,stroke-width:2px;
```

<style>
 .root { fill:#f0f0f0; stroke:#333; stroke-width:2px; }
</style>
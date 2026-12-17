# FoodBridge: Day 1 design

## Problem

Food businesses often have safe surplus food near closing time, but NGOs hear about it too late, and phone or chat arrangements leave quantity, pickup time and collection unclear.

## Proposed solution

A web platform where verified donors list surplus food, verified recipients reserve it, and both sides confirm the handover. Only verified quantities count as redistributed. A listing is not a safety guarantee: donors give accurate information and recipients inspect at collection.

## Actors

|Actor|Responsibilities|
|-|-|
|Donor|Manages listings, agrees pickup slot, confirms handover|
|Recipient|Searches, reserves, proposes slot, confirms receipt|
|Volunteer|Accepts assigned pickups, updates progress, uploads proof|
|Admin (our addition)|Approves organizations|

## Use-case diagram

```mermaid
flowchart LR
  D\\\[Donor] --> U1(\\\[Manage listings]) \\\& U4(\\\[Agree pickup slot]) \\\& U6(\\\[Verify handover])
  R\\\[Recipient] --> U2(\\\[Search listings]) \\\& U3(\\\[Reserve food]) \\\& U4 \\\& U6
  V\\\[Volunteer] --> U5(\\\[Update pickup and upload proof])
  A\\\[Admin] --> U7(\\\[Approve organizations])
  D \\\& R --> U8(\\\[View impact report])
```

## Business workflow

```mermaid
flowchart TD
  A\\\[Donor publishes listing] --> B{Reserved before deadline?}
  B -- No --> X\\\[Expired]
  B -- Yes --> C\\\[Recipient reserves quantity]
  C --> E\\\[Pickup slot agreed]
  E --> F\\\[Food collected]
  F --> G{Quantities match?}
  G -- Yes --> H\\\[Verified]
  G -- No --> I\\\[Discrepancy note recorded] --> H
```

Both parties must confirm before anything is Verified.

## ER diagram

```mermaid
erDiagram
  USER ||--o{ ORGANIZATION\\\_MEMBER : has
  ORGANIZATION ||--o{ ORGANIZATION\\\_MEMBER : has
  ORGANIZATION ||--o{ FOOD\\\_LISTING : donates
  ORGANIZATION ||--o{ RESERVATION : requests
  FOOD\\\_LISTING ||--o{ RESERVATION : receives
  RESERVATION ||--o| PICKUP : schedules
  USER o|--o{ PICKUP : volunteers
  PICKUP ||--o| DONATION\\\_VERIFICATION : verifies
  USER ||--o{ NOTIFICATION : gets
  USER { bigint id PK
    string name
    string email UK
    string password\\\_hash
    string role
    string status }
  ORGANIZATION { bigint id PK
    string name
    string type
    string verification\\\_status
    string contact
    string service\\\_area }
  ORGANIZATION\\\_MEMBER { bigint user\\\_id FK
    bigint organization\\\_id FK }
  FOOD\\\_LISTING { bigint id PK
    bigint donor\\\_org\\\_id FK
    string title
    string category
    decimal quantity
    decimal available\\\_qty
    string unit
    datetime prepared\\\_at
    datetime expiry\\\_at
    string storage\\\_notes
    string allergens
    string photo\\\_url
    string location
    string status }
  RESERVATION { bigint id PK
    bigint listing\\\_id FK
    bigint recipient\\\_org\\\_id FK
    decimal requested\\\_qty
    datetime pickup\\\_slot
    string status }
  PICKUP { bigint id PK
    bigint reservation\\\_id FK, UK
    bigint volunteer\\\_id FK
    datetime scheduled\\\_at
    datetime collected\\\_at
    string status }
  DONATION\\\_VERIFICATION { bigint id PK
    bigint pickup\\\_id FK, UK
    decimal donor\\\_confirmed\\\_qty
    decimal recipient\\\_confirmed\\\_qty
    string confirmation\\\_code
    string proof\\\_url
    datetime verified\\\_at
    string discrepancy\\\_note }
  NOTIFICATION { bigint id PK
    bigint user\\\_id FK
    string type
    string message
    datetime read\\\_at
    datetime created\\\_at }
```

## Architecture

```mermaid
flowchart LR
  A\\\[React] -->|REST + JWT| B\\\[Spring Security] --> C\\\[Controllers] --> D\\\[Services] --> E\\\[JPA repositories] --> F\\\[(MySQL)]
```

## REST API plan

Only the three auth endpoints are implemented today.

|Method|Endpoint|Role|
|-|-|-|
|POST|/api/auth/register|Public|
|POST|/api/auth/login|Public|
|GET|/api/auth/me|Signed in|
|PATCH|/api/organizations/{id}/verification|Admin|
|POST|/api/listings|Donor|
|GET|/api/listings?status=\&page=\&size=|Signed in|
|PUT|/api/listings/{id}|Donor owner|
|POST|/api/listings/{id}/reservations|Recipient|
|PATCH|/api/reservations/{id}/pickup-slot|Donor, Recipient|
|POST|/api/pickups/{id}/confirm-collection|Volunteer, parties|
|POST|/api/pickups/{id}/verify|Donor, Recipient|
|GET|/api/reports/impact?from=\&to=|Organization member|




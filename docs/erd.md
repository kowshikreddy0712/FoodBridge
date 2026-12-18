---
name: erd
description: Mermaid Entity Relationship Diagram for FoodBridge
---
# FoodBridge Entity Relationship Diagram

```mermaid
erDiagram
    users {
        bigint id PK
        varchar name
        varchar email UK
        varchar password_hash
        varchar role
        bigint organization_id FK
        varchar status
        datetime_6 created_at
        datetime_6 updated_at
    }

    organizations {
        bigint id PK
        varchar name
        varchar type
        varchar verification_status
        varchar service_area
        varchar contact_info
        datetime_6 created_at
        datetime_6 updated_at
    }

    organization_members {
        bigint id PK
        bigint org_id FK
        bigint user_id FK
        varchar role
        datetime_6 created_at
    }

    food_listings {
        bigint id PK
        bigint donor_org_id FK
        bigint created_by_user_id FK
        varchar title
        varchar category
        decimal quantity
        varchar unit
        decimal reserved_qty
        datetime_6 prepared_at
        datetime_6 expiry_at
        text storage_notes
        varchar allergen_status
        text allergens
        varchar status
        varchar pickup_area
        varchar pickup_address
        bigint attested_by_user_id
        datetime_6 attested_at
        int attestation_version
        bigint version
        datetime_6 created_at
        datetime_6 updated_at
        datetime_6 published_at
        datetime_6 expired_at
        datetime_6 cancelled_at
    }

    reservations {
        bigint id PK
        bigint listing_id FK
        bigint recipient_org_id FK
        bigint created_by_user_id FK
        decimal requested_qty
        varchar pickup_slot
        varchar status
        datetime_6 created_at
        datetime_6 updated_at
    }

    pickups {
        bigint id PK
        bigint reservation_id FK, UK
        bigint volunteer_id FK
        datetime_6 scheduled_at
        datetime_6 collected_at
        varchar status
        datetime_6 created_at
        datetime_6 updated_at
    }

    donation_verifications {
        bigint id PK
        bigint pickup_id FK, UK
        decimal donor_confirmed_qty
        decimal recipient_confirmed_qty
        varchar proof_url
        varchar confirmation_code_hash
        int attempt_count
        datetime_6 verified_at
        varchar discrepancy_note
        datetime_6 created_at
    }

    notifications {
        bigint id PK
        bigint user_id FK
        varchar type
        varchar message
        varchar dedupe_key UK
        datetime_6 read_at
        datetime_6 created_at
    }

    audit_events {
        bigint id PK
        varchar aggregate_type
        bigint aggregate_id
        bigint actor_user_id
        varchar action
        varchar from_state
        varchar to_state
        text payload
        datetime_6 occurred_at
    }

    organizations ||--o{ users : "has members"
    organizations ||--o{ organization_members : "membership"
    users ||--o{ organization_members : "belongs to"
    organizations ||--o{ food_listings : "publishes"
    food_listings ||--o{ reservations : "reserved by"
    reservations ||--o| pickups : "has pickup"
    pickups ||--o| donation_verifications : "verified by"
    users ||--o{ notifications : "receives"
```
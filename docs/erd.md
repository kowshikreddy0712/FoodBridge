# Entity relationship diagram

```mermaid
erDiagram
  USERS ||--o{ ORGANIZATION_MEMBERS : has
  ORGANIZATIONS ||--o{ ORGANIZATION_MEMBERS : contains
  ORGANIZATIONS ||--o{ FOOD_LISTINGS : publishes
  FOOD_LISTINGS ||--o{ LISTING_ALLERGENS : declares
  FOOD_LISTINGS ||--o{ RESERVATIONS : receives
  ORGANIZATIONS ||--o{ RESERVATIONS : requests
  RESERVATIONS ||--o| PICKUPS : schedules
  USERS o|--o{ PICKUPS : volunteers
  PICKUPS ||--o| DONATION_VERIFICATIONS : verifies
  PICKUPS ||--o{ VERIFICATION_SUBMISSIONS : collects
  PICKUPS ||--o{ VERIFICATION_EVIDENCE : proves
  USERS ||--o{ NOTIFICATIONS : receives
  ORGANIZATIONS ||--o| NGO_FEEDBACK : submits
  USERS ||--o{ NGO_FEEDBACK : authors
```

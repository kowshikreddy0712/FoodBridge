# Architecture

```mermaid
flowchart LR
  Client --> SecurityFilterChain
  SecurityFilterChain --> Controller
  Controller --> ApplicationService
  ApplicationService --> Policy
  ApplicationService --> Repository
  ApplicationService --> DomainEventOutbox
  Repository --> MySQL
  Scheduler --> ApplicationService
  OutboxDispatcher --> NotificationPort
```

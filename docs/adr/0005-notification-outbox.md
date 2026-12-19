# ADR-0005: Transactional notification outbox

Accepted. State changes and notifications are committed in one transaction. Outbox dedupe keys enforce unique alerts at the database level.

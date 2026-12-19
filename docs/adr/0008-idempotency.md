# ADR-0008: Reservation idempotency

Accepted. Idempotency is scoped to `(user_id, key)`. Reusing a key with the same payload hash returns the stored response; reuse with another payload returns 409.

# ADR-0001: Locking strategy

Accepted. Reservations use a pessimistic write lock on `food_listings` plus a conditional update. This protects the high-contention last units and makes the capacity invariant explicit. Listing edits use optimistic `@Version` locking because they are low-contention and stale writes should be rejected for user-visible refresh.

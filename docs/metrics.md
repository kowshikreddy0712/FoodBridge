# Impact metric definitions

- **listed:** count and quantity of listings whose `published_at` falls in the inclusive date range.
- **reserved:** requested quantity of active reservations created in range.
- **verified:** quantity of reservations in `VERIFIED` with `verified_at` in range. This is the only redistribution metric.
- **disputed:** quantity of reservations in `DISPUTED`.
- **collected_unverified:** quantity of reservations in `COLLECTED` after the verification window.
- **expired:** unreserved quantity of listings expired in range.
- **unfulfilled:** verified leftover or expired reserved quantity released back to supply.
- **completed_pickups:** pickups in `COLLECTED` or `VERIFIED` in range.
- **average_time_to_collection:** mean `collected_at - reservation.created_at` for collected or verified reservations. Null with no observations.

Quantities are grouped per unit. Meals estimates are omitted unless a unit factor is configured.

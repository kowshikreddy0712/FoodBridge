package com.foodbridge.pickup;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PickupRepository extends JpaRepository<Pickup, Long> {
    List<Pickup> findByVolunteerIdOrderByScheduledAtAsc(Long volunteerId);
    Optional<Pickup> findByReservationId(Long reservationId);
}

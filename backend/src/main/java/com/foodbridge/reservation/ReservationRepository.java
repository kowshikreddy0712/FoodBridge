package com.foodbridge.reservation;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    Page<Reservation> findByRecipientOrgIdOrderByCreatedAtDesc(Long recipientOrgId, Pageable pageable);

    @Query("""
        SELECT r FROM Reservation r
        JOIN FoodListing l ON r.listingId = l.id
        WHERE l.donorOrgId = :donorOrgId
        ORDER BY r.createdAt DESC
        """)
    Page<Reservation> findByDonorOrgId(@Param("donorOrgId") Long donorOrgId, Pageable pageable);

    List<Reservation> findByStatusAndHoldExpiresAtBefore(ReservationStatus status, Instant cutoff);

    List<Reservation> findByListingId(Long listingId);

    List<Reservation> findByCreatedAtBetween(Instant from, Instant to);

    List<Reservation> findByStatusAndVerifiedAtBetween(ReservationStatus status, Instant from, Instant to);

    @Query("""
        SELECT r FROM Reservation r
        JOIN FoodListing l ON r.listingId = l.id
        WHERE l.title LIKE CONCAT(:prefix, '%')
          AND r.status IN :statuses
        ORDER BY r.createdAt ASC
        """)
    List<Reservation> findDemoReservationsInStatuses(
        @Param("prefix") String prefix,
        @Param("statuses") Collection<ReservationStatus> statuses
    );
}

package com.foodbridge.pickup;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PickupRepository extends JpaRepository<PickupEntity, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PickupEntity p WHERE p.id = :id")
    Optional<PickupEntity> findByIdForUpdate(@Param("id") Long id);

    Optional<PickupEntity> findByReservationId(Long reservationId);

    List<PickupEntity> findByReservationIdIn(Collection<Long> reservationIds);

    List<PickupEntity> findByVolunteerIdOrderByScheduledAtAsc(Long volunteerId);

    List<PickupEntity> findByNeedsBackupTrueAndStatusInOrderByScheduledAtAsc(List<PickupStatus> statuses);

    @Query("""
        SELECT p FROM PickupEntity p
        JOIN ReservationEntity r ON r.id = p.reservationId
        WHERE r.recipientOrgId = :recipientOrgId
        ORDER BY p.createdAt DESC
        """)
    List<PickupEntity> findByRecipientOrgId(@Param("recipientOrgId") Long recipientOrgId);

    @Query("""
        SELECT p FROM PickupEntity p
        JOIN ReservationEntity r ON r.id = p.reservationId
        JOIN FoodListingEntity l ON l.id = r.listingId
        WHERE l.donorOrgId = :donorOrgId
        ORDER BY p.createdAt DESC
        """)
    List<PickupEntity> findByDonorOrgId(@Param("donorOrgId") Long donorOrgId);

    List<PickupEntity> findAllByOrderByCreatedAtDesc();
}

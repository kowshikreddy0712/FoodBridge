package com.foodbridge.reservation;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

import com.foodbridge.listing.ListingUnit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservationRepository extends JpaRepository<ReservationEntity, Long> {
    List<ReservationEntity> findByListingId(Long listingId);
    List<ReservationEntity> findByListingIdAndStatusIn(Long listingId, Collection<ReservationStatus> statuses);
    List<ReservationEntity> findByRecipientOrgIdOrderByCreatedAtDesc(Long recipientOrgId);
    List<ReservationEntity> findAllByOrderByCreatedAtDesc();

    @Query("""
        SELECT r FROM ReservationEntity r
        JOIN FoodListingEntity l ON l.id = r.listingId
        WHERE l.donorOrgId = :donorOrgId
        ORDER BY r.createdAt DESC
        """)
    List<ReservationEntity> findByDonorOrgId(@Param("donorOrgId") Long donorOrgId);

    List<ReservationEntity> findByStatusAndHoldExpiresAtLessThanEqual(ReservationStatus status, Instant now);

    @Query("""
        SELECT l.unit, COUNT(r), COALESCE(SUM(r.verifiedQty), 0)
        FROM ReservationEntity r
        JOIN FoodListingEntity l ON l.id = r.listingId
        WHERE r.status = :status AND r.verifiedQty IS NOT NULL
        GROUP BY l.unit
        """)
    List<Object[]> summarizeVerifiedByUnit(@Param("status") ReservationStatus status);
}

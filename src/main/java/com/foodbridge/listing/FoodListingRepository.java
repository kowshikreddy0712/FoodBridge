package com.foodbridge.listing;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FoodListingRepository extends JpaRepository<FoodListing, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM FoodListing l WHERE l.id = :id")
    Optional<FoodListing> findByIdForUpdate(@Param("id") Long id);

    @Query("""
        SELECT l FROM FoodListing l
        WHERE (:status IS NULL OR l.status = :status)
          AND (:category IS NULL OR LOWER(l.category) = LOWER(:category))
          AND (:pickupArea IS NULL OR LOWER(l.pickupArea) LIKE LOWER(CONCAT('%', :pickupArea, '%')))
          AND (:donorOrgId IS NULL OR l.donorOrgId = :donorOrgId)
        """)
    Page<FoodListing> search(
        @Param("status") ListingStatus status,
        @Param("category") String category,
        @Param("pickupArea") String pickupArea,
        @Param("donorOrgId") Long donorOrgId,
        Pageable pageable
    );

    List<FoodListing> findByStatusAndExpiryAtBefore(ListingStatus status, Instant cutoff);

    List<FoodListing> findByPublishedAtBetween(Instant from, Instant to);

    List<FoodListing> findByStatusAndUpdatedAtBetween(ListingStatus status, Instant from, Instant to);
}

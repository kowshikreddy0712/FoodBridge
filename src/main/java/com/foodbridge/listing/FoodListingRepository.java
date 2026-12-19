package com.foodbridge.listing;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FoodListingRepository extends JpaRepository<FoodListingEntity, Long>,
    JpaSpecificationExecutor<FoodListingEntity> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM FoodListingEntity l WHERE l.id = :id")
    Optional<FoodListingEntity> findByIdForUpdate(@Param("id") Long id);

    List<FoodListingEntity> findByStatusAndExpiryAtLessThanEqual(ListingStatus status, Instant now);
    Optional<FoodListingEntity> findByPassportRef(String passportRef);
    List<FoodListingEntity> findByDonorOrgId(Long donorOrgId);
    long countByPublishedAtIsNotNull();

    @Query("""
        SELECT l FROM FoodListingEntity l
        WHERE l.status = :status
          AND l.expiryAt > :now
          AND (l.quantity - l.reservedQty) > 0
        ORDER BY l.expiryAt ASC
        """)
    List<FoodListingEntity> findAvailableForPreview(@Param("status") ListingStatus status,
                                                    @Param("now") Instant now,
                                                    Pageable pageable);
}

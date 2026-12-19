package com.foodbridge.listing;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ListingChangeRequestRepository extends JpaRepository<ListingChangeRequestEntity, Long> {
    List<ListingChangeRequestEntity> findByListingIdOrderByCreatedAtDesc(Long listingId);
    List<ListingChangeRequestEntity> findByListingIdAndStatus(Long listingId, ChangeRequestStatus status);
    List<ListingChangeRequestEntity> findByListingIdInAndStatus(Collection<Long> listingIds, ChangeRequestStatus status);
}

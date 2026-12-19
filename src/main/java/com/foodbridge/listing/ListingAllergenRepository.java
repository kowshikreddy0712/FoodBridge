package com.foodbridge.listing;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ListingAllergenRepository extends JpaRepository<ListingAllergenEntity, ListingAllergenId> {
    List<ListingAllergenEntity> findByIdListingId(Long listingId);
    List<ListingAllergenEntity> findByIdListingIdIn(Collection<Long> listingIds);
    void deleteByIdListingId(Long listingId);
}

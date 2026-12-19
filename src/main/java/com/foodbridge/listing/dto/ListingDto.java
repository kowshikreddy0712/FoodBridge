package com.foodbridge.listing.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.foodbridge.listing.AllergenStatus;
import com.foodbridge.listing.ChangeRequestStatus;
import com.foodbridge.listing.ListingStatus;
import com.foodbridge.listing.ListingUnit;

public record ListingDto(
    Long id,
    Long donorOrgId,
    String donorOrgName,
    String title,
    String category,
    BigDecimal quantity,
    BigDecimal reservedQty,
    BigDecimal availableQty,
    ListingUnit unit,
    Instant preparedAt,
    Instant expiryAt,
    String storageNotes,
    AllergenStatus allergenStatus,
    List<String> allergens,
    ListingStatus status,
    String pickupArea,
    String pickupAddress,
    String photoUrl,
    Instant attestedAt,
    String attestationVersion,
    Long version,
    int urgencyScore,
    String urgencyLevel,
    Instant createdAt,
    Instant updatedAt,
    Instant publishedAt,
    List<ChangeRequestDto> pendingChangeRequests
) {
    public record ChangeRequestDto(
        Long id,
        Long listingId,
        Long proposedByUserId,
        String changesJson,
        ChangeRequestStatus status,
        Instant createdAt,
        Instant resolvedAt
    ) {}
}

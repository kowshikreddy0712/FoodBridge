package com.foodbridge.request.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.foodbridge.listing.ListingUnit;
import com.foodbridge.request.FoodRequestStatus;
import com.foodbridge.request.OfferStatus;
import com.foodbridge.request.RequestUrgency;

public record FoodRequestViewDto(
    Long id,
    Long recipientOrgId,
    String recipientOrgName,
    Long targetDonorOrgId,
    String targetDonorOrgName,
    Long areaId,
    String areaName,
    String title,
    String foodCategory,
    BigDecimal requiredQty,
    BigDecimal fulfilledQty,
    BigDecimal remainingQty,
    ListingUnit unit,
    Integer peopleCount,
    Instant neededBy,
    String dietaryNotes,
    RequestUrgency urgency,
    boolean crossRegionEnabled,
    FoodRequestStatus status,
    Instant createdAt,
    List<OfferViewDto> offers
) {
    public record OfferViewDto(
        Long id,
        Long requestId,
        Long donorOrgId,
        String donorOrgName,
        BigDecimal offeredQty,
        ListingUnit unit,
        String notes,
        OfferStatus status,
        Long listingId,
        Long reservationId,
        Instant createdAt
    ) {}
}

package com.foodbridge.reservation.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.foodbridge.listing.ListingUnit;
import com.foodbridge.pickup.PickupStatus;
import com.foodbridge.reservation.ReservationStatus;

public record ReservationDto(
    Long id,
    Long listingId,
    String listingTitle,
    ListingUnit unit,
    Long donorOrgId,
    String donorOrgName,
    Long recipientOrgId,
    String recipientOrgName,
    BigDecimal requestedQty,
    BigDecimal verifiedQty,
    ReservationStatus status,
    Instant holdExpiresAt,
    String confirmationCode,
    Long pickupId,
    PickupStatus pickupStatus,
    Instant pickupScheduledAt,
    Instant verifiedAt,
    Instant createdAt,
    Instant updatedAt
) {
}

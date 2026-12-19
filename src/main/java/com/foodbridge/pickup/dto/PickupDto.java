package com.foodbridge.pickup.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.foodbridge.listing.ListingUnit;
import com.foodbridge.pickup.PickupStatus;
import com.foodbridge.reservation.ReservationStatus;
import com.foodbridge.verification.VerificationPartyStatus;

public record PickupDto(
    Long id,
    Long reservationId,
    Long listingId,
    String listingTitle,
    BigDecimal requestedQty,
    ListingUnit unit,
    String pickupArea,
    String pickupAddress,
    Long donorOrgId,
    String donorOrgName,
    Long recipientOrgId,
    String recipientOrgName,
    Long volunteerId,
    String volunteerName,
    Instant scheduledAt,
    String proposedBy,
    String slotNotes,
    Instant collectedAt,
    PickupStatus status,
    ReservationStatus reservationStatus,
    VerificationPartyStatus verificationStatus,
    Long version,
    Instant createdAt,
    Instant updatedAt
) {
}

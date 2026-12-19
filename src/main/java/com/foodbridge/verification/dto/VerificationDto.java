package com.foodbridge.verification.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.foodbridge.listing.ListingUnit;
import com.foodbridge.reservation.ReservationStatus;
import com.foodbridge.verification.VerificationPartyStatus;

public record VerificationDto(
    Long id,
    Long pickupId,
    Long reservationId,
    Long listingId,
    String listingTitle,
    BigDecimal requestedQty,
    ListingUnit unit,
    VerificationPartyStatus verificationStatus,
    ReservationStatus reservationStatus,
    BigDecimal donorConfirmedQty,
    BigDecimal recipientConfirmedQty,
    int verificationAttempts,
    String discrepancyNote,
    Instant verifiedAt,
    List<EvidenceDto> evidence,
    Instant createdAt,
    Instant updatedAt
) {
    public record EvidenceDto(
        Long id,
        Long pickupId,
        Long uploadedByUserId,
        String mediaType,
        String sha256,
        long originalSize,
        Instant createdAt
    ) {}
}

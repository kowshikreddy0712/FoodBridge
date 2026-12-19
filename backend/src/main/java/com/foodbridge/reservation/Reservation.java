package com.foodbridge.reservation;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import com.foodbridge.common.exception.ApiException;

@Entity
@Table(name = "reservations")
public class Reservation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "listing_id", nullable = false)
    private Long listingId;

    @Column(name = "recipient_org_id", nullable = false)
    private Long recipientOrgId;

    @Column(name = "created_by_user_id", nullable = false)
    private Long createdByUserId;

    @Column(name = "requested_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal requestedQty;

    @Column(name = "verified_qty", precision = 12, scale = 3)
    private BigDecimal verifiedQty;

    @Column(name = "pickup_slot_at")
    private Instant pickupSlotAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ReservationStatus status = ReservationStatus.RESERVED;

    @Column(name = "hold_expires_at")
    private Instant holdExpiresAt;

    @Column(name = "verified_at")
    private Instant verifiedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Reservation() {}

    public Reservation(
        Long listingId,
        Long recipientOrgId,
        Long createdByUserId,
        BigDecimal requestedQty,
        Instant holdExpiresAt,
        Instant now
    ) {
        this(listingId, recipientOrgId, createdByUserId, requestedQty, holdExpiresAt, now, now);
    }

    public Reservation(
        Long listingId,
        Long recipientOrgId,
        Long createdByUserId,
        BigDecimal requestedQty,
        Instant holdExpiresAt,
        Instant createdAt,
        Instant updatedAt
    ) {
        this.listingId = listingId;
        this.recipientOrgId = recipientOrgId;
        this.createdByUserId = createdByUserId;
        this.requestedQty = requestedQty;
        this.status = ReservationStatus.RESERVED;
        this.holdExpiresAt = holdExpiresAt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public void confirmPickupSlot(Instant slotAt, Instant now) {
        if (this.status != ReservationStatus.RESERVED && this.status != ReservationStatus.PICKUP_CONFIRMED) {
            throw ApiException.conflict("INVALID_RESERVATION_STATE",
                "Pickup slot can only be set while reservation is RESERVED or PICKUP_CONFIRMED");
        }
        this.pickupSlotAt = slotAt;
        this.status = ReservationStatus.PICKUP_CONFIRMED;
        this.holdExpiresAt = null;
        this.updatedAt = now;
    }

    public void markCollected(Instant now) {
        if (this.status != ReservationStatus.PICKUP_CONFIRMED) {
            throw ApiException.conflict("INVALID_RESERVATION_STATE",
                "Reservation must be PICKUP_CONFIRMED before collection");
        }
        this.status = ReservationStatus.COLLECTED;
        this.updatedAt = now;
    }

    public void markVerified(BigDecimal verifiedQty, Instant now) {
        if (this.status != ReservationStatus.COLLECTED && this.status != ReservationStatus.DISPUTED) {
            throw ApiException.conflict("INVALID_RESERVATION_STATE",
                "Reservation must be COLLECTED or DISPUTED to verify");
        }
        this.verifiedQty = verifiedQty;
        this.verifiedAt = now;
        this.status = ReservationStatus.VERIFIED;
        this.updatedAt = now;
    }

    public void markDisputed(Instant now) {
        if (this.status != ReservationStatus.COLLECTED) {
            throw ApiException.conflict("INVALID_RESERVATION_STATE",
                "Only COLLECTED reservations can be marked DISPUTED");
        }
        this.status = ReservationStatus.DISPUTED;
        this.updatedAt = now;
    }

    public void cancel(Instant now) {
        if (this.status != ReservationStatus.RESERVED && this.status != ReservationStatus.PICKUP_CONFIRMED) {
            throw ApiException.conflict("INVALID_RESERVATION_STATE",
                "Only RESERVED or PICKUP_CONFIRMED reservations can be cancelled");
        }
        this.status = ReservationStatus.CANCELLED;
        this.updatedAt = now;
    }

    public void expire(Instant now) {
        if (this.status == ReservationStatus.RESERVED) {
            this.status = ReservationStatus.EXPIRED;
            this.updatedAt = now;
        }
    }

    public Long getId() { return id; }
    public Long getListingId() { return listingId; }
    public Long getRecipientOrgId() { return recipientOrgId; }
    public Long getCreatedByUserId() { return createdByUserId; }
    public BigDecimal getRequestedQty() { return requestedQty; }
    public BigDecimal getVerifiedQty() { return verifiedQty; }
    public Instant getPickupSlotAt() { return pickupSlotAt; }
    public ReservationStatus getStatus() { return status; }
    public Instant getHoldExpiresAt() { return holdExpiresAt; }
    public Instant getVerifiedAt() { return verifiedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}

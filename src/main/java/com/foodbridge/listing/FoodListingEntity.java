package com.foodbridge.listing;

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
import jakarta.persistence.Version;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "food_listings")
public class FoodListingEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "donor_org_id", nullable = false)
    private Long donorOrgId;

    @Column(name = "created_by_user_id", nullable = false)
    private Long createdByUserId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 80)
    private String category;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ListingUnit unit;

    @Column(name = "reserved_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal reservedQty = BigDecimal.ZERO;

    @Column(name = "prepared_at")
    private Instant preparedAt;

    @Column(name = "expiry_at", nullable = false)
    private Instant expiryAt;

    @Column(name = "storage_notes", columnDefinition = "TEXT")
    private String storageNotes;

    @Enumerated(EnumType.STRING)
    @Column(name = "allergen_status", nullable = false, length = 30)
    private AllergenStatus allergenStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ListingStatus status;

    @Column(name = "pickup_area", length = 100)
    private String pickupArea;

    @Column(name = "pickup_address", length = 255)
    private String pickupAddress;

    @Column(precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(precision = 10, scale = 7)
    private BigDecimal longitude;

    @Column(name = "photo_url", length = 500)
    private String photoUrl;

    @Column(name = "source_type", nullable = false, length = 30)
    private String sourceType = "DONOR";

    @Column(name = "sourcing_visit_id")
    private Long sourcingVisitId;

    @Column(name = "event_id")
    private Long eventId;

    @Column(name = "passport_ref", unique = true, columnDefinition = "CHAR(36)")
    private String passportRef;

    @Column(name = "attested_by_user_id")
    private Long attestedByUserId;

    @Column(name = "attested_at")
    private Instant attestedAt;

    @Column(name = "attestation_version", length = 40)
    private String attestationVersion;

    @Version
    @Column(nullable = false)
    private Long version = 0L;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "expired_at")
    private Instant expiredAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    public BigDecimal getAvailableQty() {
        return quantity.subtract(reservedQty);
    }
}

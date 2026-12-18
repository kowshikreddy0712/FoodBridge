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

import com.foodbridge.common.exception.ApiException;

@Entity
@Table(name = "food_listings")
public class FoodListing {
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

    @Column(name = "reserved_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal reservedQty = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FoodUnit unit;

    @Column(name = "prepared_at")
    private Instant preparedAt;

    @Column(name = "expiry_at", nullable = false)
    private Instant expiryAt;

    @Column(name = "storage_notes", columnDefinition = "TEXT")
    private String storageNotes;

    @Enumerated(EnumType.STRING)
    @Column(name = "allergen_status", nullable = false, length = 20)
    private AllergenStatus allergenStatus;

    @Column(length = 500)
    private String allergens;

    @Column(name = "pickup_area", length = 120)
    private String pickupArea;

    @Column(name = "pickup_district", length = 80)
    private String pickupDistrict;

    @Column(name = "pickup_address", length = 255)
    private String pickupAddress;

    @Column(name = "donor_attested", nullable = false)
    private boolean donorAttested;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ListingStatus status = ListingStatus.DRAFT;

    @Version
    private long version;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected FoodListing() {}

    public FoodListing(
        Long donorOrgId,
        Long createdByUserId,
        String title,
        String category,
        BigDecimal quantity,
        FoodUnit unit,
        Instant preparedAt,
        Instant expiryAt,
        String storageNotes,
        AllergenStatus allergenStatus,
        String allergens,
        String pickupArea,
        String pickupDistrict,
        String pickupAddress,
        boolean donorAttested,
        Instant now
    ) {
        this.donorOrgId = donorOrgId;
        this.createdByUserId = createdByUserId;
        this.title = title;
        this.category = category;
        this.quantity = quantity;
        this.reservedQty = BigDecimal.ZERO;
        this.unit = unit;
        this.preparedAt = preparedAt;
        this.expiryAt = expiryAt;
        this.storageNotes = storageNotes;
        this.allergenStatus = allergenStatus;
        this.allergens = allergens;
        this.pickupArea = pickupArea;
        this.pickupDistrict = pickupDistrict;
        this.pickupAddress = pickupAddress;
        this.donorAttested = donorAttested;
        this.status = ListingStatus.DRAFT;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public BigDecimal availableQty() {
        return quantity.subtract(reservedQty);
    }

    public void updateDetails(
        String title,
        String category,
        BigDecimal quantity,
        FoodUnit unit,
        Instant preparedAt,
        Instant expiryAt,
        String storageNotes,
        AllergenStatus allergenStatus,
        String allergens,
        String pickupArea,
        String pickupDistrict,
        String pickupAddress,
        Instant now
    ) {
        if (this.status == ListingStatus.CANCELLED || this.status == ListingStatus.EXPIRED) {
            throw ApiException.conflict("INVALID_LISTING_STATE", "Cannot edit a closed listing");
        }
        if (quantity.compareTo(this.reservedQty) < 0) {
            throw ApiException.badRequest("QUANTITY_BELOW_RESERVED",
                "Quantity cannot be less than already reserved quantity (" + this.reservedQty + ")");
        }
        this.title = title;
        this.category = category;
        this.quantity = quantity;
        this.unit = unit;
        this.preparedAt = preparedAt;
        this.expiryAt = expiryAt;
        this.storageNotes = storageNotes;
        this.allergenStatus = allergenStatus;
        this.allergens = allergens;
        this.pickupArea = pickupArea;
        this.pickupDistrict = pickupDistrict;
        this.pickupAddress = pickupAddress;
        this.updatedAt = now;
    }

    public void publish(boolean attested, Instant now) {
        if (this.status != ListingStatus.DRAFT) {
            throw ApiException.conflict("INVALID_LISTING_STATE", "Only DRAFT listings can be published");
        }
        if (!attested && !this.donorAttested) {
            throw ApiException.badRequest("ATTESTATION_REQUIRED",
                "Donor safety and accuracy attestation is required before publishing");
        }
        if (!this.expiryAt.isAfter(now)) {
            throw ApiException.badRequest("LISTING_EXPIRED", "Cannot publish a listing whose expiryAt is in the past");
        }
        this.donorAttested = true;
        this.status = ListingStatus.AVAILABLE;
        this.publishedAt = now;
        this.updatedAt = now;
    }

    public void reserve(BigDecimal requestedQty, Instant now) {
        if (this.status != ListingStatus.AVAILABLE) {
            throw ApiException.conflict("LISTING_NOT_AVAILABLE", "Listing is not available for reservation");
        }
        if (!this.expiryAt.isAfter(now)) {
            throw ApiException.conflict("LISTING_EXPIRED", "Listing has already expired");
        }
        if (requestedQty.compareTo(BigDecimal.ZERO) <= 0) {
            throw ApiException.badRequest("INVALID_QUANTITY", "Requested quantity must be positive");
        }
        if (availableQty().compareTo(requestedQty) < 0) {
            throw ApiException.conflict("INSUFFICIENT_QUANTITY",
                "Only " + availableQty() + " " + unit + " available");
        }
        this.reservedQty = this.reservedQty.add(requestedQty);
        this.updatedAt = now;
    }

    public void releaseReservation(BigDecimal qty, Instant now) {
        BigDecimal updated = this.reservedQty.subtract(qty);
        this.reservedQty = updated.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : updated;
        this.updatedAt = now;
    }

    public void cancel(Instant now) {
        if (this.status == ListingStatus.CANCELLED || this.status == ListingStatus.EXPIRED) {
            throw ApiException.conflict("INVALID_LISTING_STATE", "Listing is already closed");
        }
        if (this.reservedQty.compareTo(BigDecimal.ZERO) > 0) {
            throw ApiException.conflict("ACTIVE_RESERVATIONS_EXIST",
                "Cannot cancel listing while active reservations exist");
        }
        this.status = ListingStatus.CANCELLED;
        this.updatedAt = now;
    }

    public void expire(Instant now) {
        if (this.status == ListingStatus.AVAILABLE) {
            this.status = ListingStatus.EXPIRED;
            this.updatedAt = now;
        }
    }

    public Long getId() { return id; }
    public Long getDonorOrgId() { return donorOrgId; }
    public Long getCreatedByUserId() { return createdByUserId; }
    public String getTitle() { return title; }
    public String getCategory() { return category; }
    public BigDecimal getQuantity() { return quantity; }
    public BigDecimal getReservedQty() { return reservedQty; }
    public FoodUnit getUnit() { return unit; }
    public Instant getPreparedAt() { return preparedAt; }
    public Instant getExpiryAt() { return expiryAt; }
    public String getStorageNotes() { return storageNotes; }
    public AllergenStatus getAllergenStatus() { return allergenStatus; }
    public String getAllergens() { return allergens; }
    public String getPickupArea() { return pickupArea; }
    public String getPickupDistrict() { return pickupDistrict; }
    public String getPickupAddress() { return pickupAddress; }
    public boolean isDonorAttested() { return donorAttested; }
    public ListingStatus getStatus() { return status; }
    public long getVersion() { return version; }
    public Instant getPublishedAt() { return publishedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}

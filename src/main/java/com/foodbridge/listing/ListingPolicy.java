package com.foodbridge.listing;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.auth.UserRole;
import com.foodbridge.common.api.ApiException;
import com.foodbridge.organization.OrganizationMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ListingPolicy {
    private final OrganizationMemberRepository memberRepository;

    public void validateDeadlinesAndQuantity(BigDecimal quantity, Instant preparedAt, Instant expiryAt, Instant now) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw ApiException.unprocessable("INVALID_QUANTITY", "Quantity must be positive");
        }
        if (expiryAt == null || !expiryAt.isAfter(now)) {
            throw ApiException.unprocessable("INVALID_EXPIRY", "Pickup deadline / expiry must be in the future");
        }
        if (preparedAt != null && preparedAt.isAfter(expiryAt)) {
            throw ApiException.unprocessable("INVALID_DATE_RANGE",
                "Preparation time cannot be after expiry time");
        }
    }

    public void validateMandatorySafetyFields(FoodListingEntity listing, List<String> allergens,
                                              boolean attestationAccepted, Instant now) {
        validateDeadlinesAndQuantity(listing.getQuantity(), listing.getPreparedAt(), listing.getExpiryAt(), now);

        if (listing.getPreparedAt() == null) {
            throw ApiException.badRequest("MISSING_SAFETY_FIELDS",
                "Prepared/packed time is required before publishing");
        }
        if (listing.getStorageNotes() == null || listing.getStorageNotes().isBlank()) {
            throw ApiException.badRequest("MISSING_SAFETY_FIELDS",
                "Storage notes are required before publishing");
        }
        if (listing.getAllergenStatus() == AllergenStatus.DECLARED
            && (allergens == null || allergens.isEmpty())) {
            throw ApiException.badRequest("MISSING_SAFETY_FIELDS",
                "At least one allergen must be specified when allergen status is DECLARED");
        }
        if (listing.getPickupArea() == null || listing.getPickupArea().isBlank()
            || listing.getPickupAddress() == null || listing.getPickupAddress().isBlank()) {
            throw ApiException.badRequest("MISSING_SAFETY_FIELDS",
                "Pickup area and pickup address are required before publishing");
        }
        if (!attestationAccepted) {
            throw ApiException.badRequest("ATTESTATION_REQUIRED",
                "Donor food information attestation must be accepted before publishing");
        }
    }

    public void requireDonorOwner(AuthenticatedUser user, FoodListingEntity listing) {
        if (user.role() != UserRole.DONOR) {
            throw ApiException.forbidden("DONOR_REQUIRED", "Only donor users can modify listings");
        }
        if (!memberRepository.existsByIdOrgIdAndIdUserId(listing.getDonorOrgId(), user.userId())) {
            throw ApiException.notFound("Listing not found");
        }
    }
}

package com.foodbridge.listing.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.foodbridge.listing.AllergenStatus;
import com.foodbridge.listing.ListingUnit;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateListingRequest(
    @NotBlank(message = "Title is required")
    @Size(max = 200, message = "Title must not exceed 200 characters")
    String title,

    @NotBlank(message = "Category is required")
    @Size(max = 80, message = "Category must not exceed 80 characters")
    String category,

    @NotNull(message = "Quantity is required")
    @DecimalMin(value = "0.001", message = "Quantity must be positive")
    BigDecimal quantity,

    @NotNull(message = "Unit is required")
    ListingUnit unit,

    Instant preparedAt,

    @NotNull(message = "Expiry / pickup deadline is required")
    Instant expiryAt,

    @Size(max = 2000, message = "Storage notes must not exceed 2000 characters")
    String storageNotes,

    @NotNull(message = "Allergen status is required")
    AllergenStatus allergenStatus,

    List<@NotBlank @Size(max = 100) String> allergens,

    @Size(max = 100, message = "Pickup area must not exceed 100 characters")
    String pickupArea,

    @Size(max = 255, message = "Pickup address must not exceed 255 characters")
    String pickupAddress,

    @Size(max = 500, message = "Photo URL must not exceed 500 characters")
    String photoUrl,

    Boolean attestationAccepted,

    Boolean publish
) {
}

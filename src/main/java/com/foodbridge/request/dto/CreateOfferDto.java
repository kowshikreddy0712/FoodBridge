package com.foodbridge.request.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateOfferDto(
    @NotNull(message = "Offered quantity is required")
    @DecimalMin(value = "0.001", message = "Offered quantity must be positive")
    BigDecimal offeredQty,

    @Size(max = 500)
    String notes,

    Long existingListingId
) {
}

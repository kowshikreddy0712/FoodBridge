package com.foodbridge.request.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.foodbridge.listing.ListingUnit;
import com.foodbridge.request.RequestUrgency;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateFoodRequestDto(
    @NotBlank(message = "Title is required")
    @Size(max = 200)
    String title,

    @NotBlank(message = "Food category is required")
    @Size(max = 80)
    String foodCategory,

    @NotNull(message = "Required quantity is required")
    @DecimalMin(value = "0.001", message = "Required quantity must be positive")
    BigDecimal requiredQty,

    @NotNull(message = "Unit is required")
    ListingUnit unit,

    Integer peopleCount,

    @NotNull(message = "Needed-by time is required")
    Instant neededBy,

    @Size(max = 500)
    String dietaryNotes,

    RequestUrgency urgency,

    Long targetDonorOrgId,

    Long areaId,

    @Size(max = 100)
    String areaName,

    Boolean crossRegionEnabled
) {
}

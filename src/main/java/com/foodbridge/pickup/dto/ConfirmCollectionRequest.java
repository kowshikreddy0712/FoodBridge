package com.foodbridge.pickup.dto;

import jakarta.validation.constraints.Size;

public record ConfirmCollectionRequest(
    @Size(max = 500, message = "Notes must not exceed 500 characters")
    String notes
) {
}

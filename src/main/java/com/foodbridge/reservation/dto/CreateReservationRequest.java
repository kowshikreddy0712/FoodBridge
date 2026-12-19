package com.foodbridge.reservation.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public record CreateReservationRequest(
    @NotNull(message = "Requested quantity is required")
    @DecimalMin(value = "0.001", message = "Requested quantity must be positive")
    BigDecimal requestedQty
) {
}

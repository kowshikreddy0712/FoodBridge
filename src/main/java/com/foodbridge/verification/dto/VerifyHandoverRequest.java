package com.foodbridge.verification.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record VerifyHandoverRequest(
    @NotNull(message = "Confirmed quantity is required")
    @DecimalMin(value = "0.000", message = "Confirmed quantity cannot be negative")
    BigDecimal confirmedQty,

    @Size(max = 32, message = "Confirmation code is too long")
    String confirmationCode,

    @Size(max = 1000, message = "Discrepancy note must not exceed 1000 characters")
    String discrepancyNote
) {
}

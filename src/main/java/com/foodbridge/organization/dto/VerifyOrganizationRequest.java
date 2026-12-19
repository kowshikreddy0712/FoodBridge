package com.foodbridge.organization.dto;

import com.foodbridge.organization.VerificationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record VerifyOrganizationRequest(
    @NotNull(message = "Verification status is required")
    VerificationStatus verificationStatus,

    @Size(max = 500, message = "Notes must not exceed 500 characters")
    String notes
) {
}

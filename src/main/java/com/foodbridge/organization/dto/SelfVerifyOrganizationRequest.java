package com.foodbridge.organization.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SelfVerifyOrganizationRequest(
    @NotBlank(message = "Service area is required for verification")
    @Size(max = 100, message = "Service area must not exceed 100 characters")
    String serviceArea,

    @NotBlank(message = "Contact phone or email is required for verification")
    @Size(max = 255, message = "Contact must not exceed 255 characters")
    String contact,

    @AssertTrue(message = "Compliance and food-safety responsibility attestation must be accepted")
    boolean complianceAttested
) {
}

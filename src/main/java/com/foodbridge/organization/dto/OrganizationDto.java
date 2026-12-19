package com.foodbridge.organization.dto;

import java.time.Instant;

import com.foodbridge.organization.OrganizationType;
import com.foodbridge.organization.VerificationStatus;

public record OrganizationDto(
    Long id,
    String name,
    OrganizationType type,
    VerificationStatus verificationStatus,
    String serviceArea,
    String contact,
    Instant createdAt,
    Instant updatedAt
) {
}

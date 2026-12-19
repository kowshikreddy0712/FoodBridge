package com.foodbridge.auth.dto;

import com.foodbridge.auth.UserRole;
import com.foodbridge.auth.UserStatus;
import com.foodbridge.organization.MembershipRole;
import com.foodbridge.organization.OrganizationType;
import com.foodbridge.organization.VerificationStatus;

public record AuthResponse(
    String accessToken,
    String refreshToken,
    String tokenType,
    long expiresInSeconds,
    UserDto user,
    OrganizationSummaryDto organization
) {
    public record UserDto(Long id, String name, String email, UserRole role, UserStatus status) {}

    public record OrganizationSummaryDto(
        Long id,
        String name,
        OrganizationType type,
        VerificationStatus verificationStatus,
        String serviceArea,
        String contact,
        MembershipRole membershipRole
    ) {}
}

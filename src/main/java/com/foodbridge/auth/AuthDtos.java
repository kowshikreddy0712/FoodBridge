package com.foodbridge.auth;

import java.time.Instant;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.foodbridge.organization.VerificationStatus;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 8, max = 100) String password,
        @NotNull UserRole role,
        Long organizationId,
        @Size(max = 200) String organizationName,
        @Size(max = 120) String serviceArea,
        @Size(max = 255) String contactInfo
    ) {}

    public record LoginRequest(
        @NotBlank @Email String email,
        @NotBlank String password
    ) {}

    public record OrganizationSummary(
        Long id,
        String name,
        String type,
        VerificationStatus verificationStatus,
        String serviceArea
    ) {}

    public record UserProfileResponse(
        Long id,
        String name,
        String email,
        UserRole role,
        UserStatus status,
        OrganizationSummary organization,
        Instant createdAt
    ) {}

    public record AuthResponse(
        String accessToken,
        String tokenType,
        UserProfileResponse user
    ) {}
}

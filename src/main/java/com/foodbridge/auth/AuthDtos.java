package com.foodbridge.auth;

import java.time.Instant;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.foodbridge.organization.VerificationStatus;

public class AuthDtos {

    public record RegisterRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 100) String email,
        @NotBlank @Size(min = 12, max = 100) String password,
        @NotNull UserRole role,
        Long organizationId,
        @Size(max = 200) String organizationName,
        String serviceArea,
        String contactInfo
    ) {}

    public record LoginRequest(
        @NotBlank @Email String email,
        @NotBlank String password
    ) {}

    public record AuthResponse(
        String accessToken,
        String tokenType,
        UserProfileResponse user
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

    public record OrganizationSummary(
        Long id,
        String name,
        String type,
        VerificationStatus verificationStatus,
        String serviceArea
    ) {}
}

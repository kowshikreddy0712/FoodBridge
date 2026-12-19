package com.foodbridge.auth.dto;

import com.foodbridge.auth.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
    @NotBlank(message = "Name is required")
    @Size(max = 120, message = "Name must not exceed 120 characters")
    String name,

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    @Size(max = 255, message = "Email must not exceed 255 characters")
    String email,

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
    String password,

    @NotNull(message = "Role is required")
    UserRole role,

    @Size(max = 200, message = "Organization name must not exceed 200 characters")
    String organizationName,

    @Size(max = 100, message = "Service area must not exceed 100 characters")
    String serviceArea,

    @Size(max = 255, message = "Contact must not exceed 255 characters")
    String contact
) {
}

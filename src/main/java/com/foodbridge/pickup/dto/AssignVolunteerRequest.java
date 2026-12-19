package com.foodbridge.pickup.dto;

import jakarta.validation.constraints.NotNull;

public record AssignVolunteerRequest(
    @NotNull(message = "Volunteer ID is required")
    Long volunteerId
) {
}

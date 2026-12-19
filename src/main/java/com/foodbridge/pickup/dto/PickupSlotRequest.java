package com.foodbridge.pickup.dto;

import java.time.Instant;

import jakarta.validation.constraints.Size;

public record PickupSlotRequest(
    Instant scheduledAt,

    SlotAction action,

    Long volunteerId,

    @Size(max = 500, message = "Notes must not exceed 500 characters")
    String notes
) {
    public enum SlotAction {
        PROPOSE,
        CONFIRM
    }
}

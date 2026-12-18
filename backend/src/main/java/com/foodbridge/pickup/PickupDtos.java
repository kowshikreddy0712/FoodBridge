package com.foodbridge.pickup;

import java.time.Instant;
import java.util.List;

import jakarta.validation.constraints.NotNull;

public class PickupDtos {

    public record PickupResponse(
        Long id,
        Long reservationId,
        Long volunteerId,
        String district,
        String location,
        String status,
        Instant scheduledAt,
        Instant collectedAt,
        double estimatedDistanceKm,
        int estimatedMinutes
    ) {}

    public record RouteOptimizationResponse(
        List<PickupResponse> optimizedStops,
        double totalDistanceKm,
        int totalEstimatedMinutes,
        String summary
    ) {}

    public record VerifyHandoverRequest(
        @NotNull Double donorConfirmedQty,
        @NotNull Double recipientConfirmedQty,
        String confirmationCode,
        String discrepancyNote
    ) {}
}

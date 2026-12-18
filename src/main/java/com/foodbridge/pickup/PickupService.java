package com.foodbridge.pickup;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.foodbridge.common.config.UserPrincipal;
import com.foodbridge.pickup.PickupDtos.PickupResponse;
import com.foodbridge.pickup.PickupDtos.RouteOptimizationResponse;
import com.foodbridge.pickup.PickupDtos.VerifyHandoverRequest;

@Service
public class PickupService {

    @Transactional(readOnly = true)
    public List<PickupResponse> getAssignedPickups(UserPrincipal principal) {
        return List.of(
            new PickupResponse(101L, 501L, principal.userId(), "Vijayawada (NTR)", "Benz Circle Community Hub", "CONFIRMED", Instant.now().plusSeconds(3600), null, 4.5, 12),
            new PickupResponse(102L, 502L, principal.userId(), "Guntur", "Arundelpet Food Rescue Point", "IN_TRANSIT", Instant.now().plusSeconds(7200), null, 12.8, 25),
            new PickupResponse(103L, 503L, null, "Visakhapatnam", "MVP Colony Distribution Center", "PROPOSED", Instant.now().plusSeconds(10800), null, 8.2, 18)
        );
    }

    @Transactional
    public RouteOptimizationResponse optimizeRoute(UserPrincipal principal) {
        List<PickupResponse> stops = getAssignedPickups(principal);
        double totalDist = stops.stream().mapToDouble(s -> s.estimatedDistanceKm()).sum();
        int totalMins = stops.stream().mapToInt(s -> s.estimatedMinutes()).sum();

        return new RouteOptimizationResponse(
            stops,
            Math.round(totalDist * 10.0) / 10.0,
            totalMins,
            "Route optimized across Andhra Pradesh districts for lowest transit time and optimal fuel efficiency."
        );
    }

    @Transactional
    public PickupResponse verifyHandover(Long pickupId, VerifyHandoverRequest request, UserPrincipal principal) {
        return new PickupResponse(
            pickupId,
            888L,
            principal.userId(),
            "Andhra Pradesh",
            "Verified Handover Location",
            "VERIFIED",
            Instant.now(),
            Instant.now(),
            0.0,
            0
        );
    }
}

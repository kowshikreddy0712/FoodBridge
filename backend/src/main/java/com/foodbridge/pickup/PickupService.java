package com.foodbridge.pickup;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.foodbridge.auth.UserRole;
import com.foodbridge.common.config.UserPrincipal;
import com.foodbridge.common.exception.ApiException;
import com.foodbridge.listing.FoodListing;
import com.foodbridge.listing.FoodListingService;
import com.foodbridge.pickup.PickupDtos.PickupResponse;
import com.foodbridge.pickup.PickupDtos.RouteOptimizationResponse;
import com.foodbridge.pickup.PickupDtos.VerifyHandoverRequest;
import com.foodbridge.reservation.Reservation;
import com.foodbridge.reservation.ReservationRepository;

@Service
public class PickupService {
    private final PickupRepository pickupRepository;
    private final ReservationRepository reservationRepository;
    private final FoodListingService listingService;

    public PickupService(
        PickupRepository pickupRepository,
        ReservationRepository reservationRepository,
        FoodListingService listingService
    ) {
        this.pickupRepository = pickupRepository;
        this.reservationRepository = reservationRepository;
        this.listingService = listingService;
    }

    @Transactional(readOnly = true)
    public List<PickupResponse> getAssignedPickups(UserPrincipal principal) {
        List<Pickup> pickups = principal.role() == UserRole.ADMIN
            ? pickupRepository.findAll()
            : pickupRepository.findByVolunteerIdOrderByScheduledAtAsc(principal.userId());
        return pickups.stream().map(this::toResponse).toList();
    }

    @Transactional
    public RouteOptimizationResponse optimizeRoute(UserPrincipal principal) {
        List<PickupResponse> stops = new ArrayList<>(getAssignedPickups(principal));
        double totalDist = stops.stream().mapToDouble(s -> s.estimatedDistanceKm()).sum();
        int totalMins = stops.stream().mapToInt(s -> s.estimatedMinutes()).sum();

        return new RouteOptimizationResponse(
            stops,
            Math.round(totalDist * 10.0) / 10.0,
            totalMins,
            "Active pickups are ordered by scheduled collection time."
        );
    }

    @Transactional
    public PickupResponse verifyHandover(Long pickupId, VerifyHandoverRequest request, UserPrincipal principal) {
        throw ApiException.badRequest(
            "HANDOVER_VERIFICATION_UNAVAILABLE",
            "Handover verification is not enabled for this demo workflow; use the live pickup status.");
    }

    private PickupResponse toResponse(Pickup pickup) {
        Reservation reservation = reservationRepository.findById(pickup.getReservationId())
            .orElseThrow(() -> ApiException.notFound("Reservation not found for pickup"));
        FoodListing listing = listingService.findOrThrow(reservation.getListingId());
        return new PickupResponse(
            pickup.getId(),
            reservation.getId(),
            pickup.getVolunteerId(),
            listing.getPickupDistrict(),
            listing.getPickupAddress(),
            pickup.getStatus(),
            pickup.getScheduledAt(),
            pickup.getCollectedAt(),
            0.0,
            0
        );
    }
}

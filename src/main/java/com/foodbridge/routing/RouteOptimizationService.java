package com.foodbridge.routing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.auth.UserRole;
import com.foodbridge.availability.AvailabilityService;
import com.foodbridge.common.api.ApiException;
import com.foodbridge.listing.FoodListingEntity;
import com.foodbridge.listing.FoodListingRepository;
import com.foodbridge.organization.OrganizationEntity;
import com.foodbridge.organization.OrganizationRepository;
import com.foodbridge.pickup.PickupEntity;
import com.foodbridge.pickup.PickupRepository;
import com.foodbridge.pickup.PickupStatus;
import com.foodbridge.pickup.VolunteerProfileController;
import com.foodbridge.pickup.VolunteerProfileEntity;
import com.foodbridge.reservation.ReservationEntity;
import com.foodbridge.reservation.ReservationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RouteOptimizationService {
    private static final double DEFAULT_LAT = 16.5062;
    private static final double DEFAULT_LNG = 80.6480;

    private final PickupRepository pickupRepository;
    private final ReservationRepository reservationRepository;
    private final FoodListingRepository listingRepository;
    private final OrganizationRepository organizationRepository;
    private final VolunteerProfileController volunteerProfileController;
    private final AvailabilityService availabilityService;
    private final RoutingAdapter routingAdapter;
    private final RoutePlanRepository routePlanRepository;
    private final RouteStopRepository routeStopRepository;
    private final Clock clock;

    @Transactional
    public RoutePlanDto optimizeMyRoute(AuthenticatedUser user) {
        if (user.role() != UserRole.VOLUNTEER) {
            throw ApiException.forbidden("VOLUNTEER_REQUIRED", "Only volunteers can optimize delivery routes");
        }
        VolunteerProfileEntity profile = volunteerProfileController.getOrCreateProfile(user.userId());
        double startLat = profile.getLatitude() != null ? profile.getLatitude().doubleValue() : DEFAULT_LAT;
        double startLng = profile.getLongitude() != null ? profile.getLongitude().doubleValue() : DEFAULT_LNG;

        List<PickupEntity> activePickups = pickupRepository.findByVolunteerIdOrderByScheduledAtAsc(user.userId())
            .stream()
            .filter(p -> p.getStatus() == PickupStatus.CONFIRMED || p.getStatus() == PickupStatus.PROPOSED)
            .toList();

        Instant now = clock.instant();
        List<TaskPair> tasks = new ArrayList<>();
        for (PickupEntity p : activePickups) {
            ReservationEntity res = reservationRepository.findById(p.getReservationId()).orElse(null);
            if (res == null) continue;
            FoodListingEntity listing = listingRepository.findById(res.getListingId()).orElse(null);
            if (listing == null) continue;
            OrganizationEntity donorOrg = organizationRepository.findById(listing.getDonorOrgId()).orElse(null);
            OrganizationEntity recOrg = organizationRepository.findById(res.getRecipientOrgId()).orElse(null);

            double dLat = listing.getLatitude() != null ? listing.getLatitude().doubleValue()
                : (donorOrg != null && donorOrg.getLatitude() != null ? donorOrg.getLatitude().doubleValue() : DEFAULT_LAT + 0.008);
            double dLng = listing.getLongitude() != null ? listing.getLongitude().doubleValue()
                : (donorOrg != null && donorOrg.getLongitude() != null ? donorOrg.getLongitude().doubleValue() : DEFAULT_LNG + 0.008);
            double rLat = recOrg != null && recOrg.getLatitude() != null ? recOrg.getLatitude().doubleValue() : DEFAULT_LAT + 0.015;
            double rLng = recOrg != null && recOrg.getLongitude() != null ? recOrg.getLongitude().doubleValue() : DEFAULT_LNG - 0.006;

            tasks.add(new TaskPair(p, res, listing, donorOrg, recOrg, dLat, dLng, rLat, rLng));
        }

        // Baseline: sequential pickup -> delivery order
        double baselineKm = 0.0;
        int baselineMin = 0;
        double bLat = startLat, bLng = startLng;
        for (TaskPair t : tasks) {
            RoutingAdapter.LegEstimate leg1 = routingAdapter.estimateLeg(bLat, bLng, t.dLat, t.dLng);
            baselineKm += leg1.distanceKm();
            baselineMin += leg1.durationMinutes() + 10;
            RoutingAdapter.LegEstimate leg2 = routingAdapter.estimateLeg(t.dLat, t.dLng, t.rLat, t.rLng);
            baselineKm += leg2.distanceKm();
            baselineMin += leg2.durationMinutes() + 10;
            bLat = t.rLat;
            bLng = t.rLng;
        }

        // Constrained nearest-neighbor heuristic: pickup must occur before delivery
        List<CandidateStop> ordered = new ArrayList<>();
        Set<Long> pickedUp = new HashSet<>();
        Set<Long> delivered = new HashSet<>();

        double curLat = startLat, curLng = startLng;
        Instant curTime = now;
        double totalKm = 0.0;
        int totalMin = 0;
        String provider = "STRAIGHT_LINE_FALLBACK";
        boolean estimatedOnly = true;

        int maxIterations = tasks.size() * 2;
        for (int step = 0; step < maxIterations; step++) {
            CandidateStop best = null;
            RoutingAdapter.LegEstimate bestLeg = null;

            for (TaskPair t : tasks) {
                if (!pickedUp.contains(t.pickup.getId())) {
                    RoutingAdapter.LegEstimate leg = routingAdapter.estimateLeg(curLat, curLng, t.dLat, t.dLng);
                    if (bestLeg == null || leg.distanceKm() < bestLeg.distanceKm()) {
                        bestLeg = leg;
                        best = new CandidateStop(t, "PICKUP",
                            "Pickup: " + t.listing.getTitle() + " (" + (t.donorOrg != null ? t.donorOrg.getName() : "Donor") + ")",
                            t.dLat, t.dLng);
                    }
                } else if (!delivered.contains(t.pickup.getId())) {
                    RoutingAdapter.LegEstimate leg = routingAdapter.estimateLeg(curLat, curLng, t.rLat, t.rLng);
                    if (bestLeg == null || leg.distanceKm() < bestLeg.distanceKm()) {
                        bestLeg = leg;
                        best = new CandidateStop(t, "DELIVERY",
                            "Deliver to " + (t.recOrg != null ? t.recOrg.getName() : "Recipient"),
                            t.rLat, t.rLng);
                    }
                }
            }

            if (best == null) break;
            provider = bestLeg.provider();
            estimatedOnly = bestLeg.estimatedOnly();

            totalKm += bestLeg.distanceKm();
            totalMin += bestLeg.durationMinutes() + 10;
            curTime = curTime.plus(bestLeg.durationMinutes() + 10L, ChronoUnit.MINUTES);
            curLat = best.lat;
            curLng = best.lng;

            boolean feasible = true;
            String reason = null;
            if (!best.task.listing.getExpiryAt().isAfter(curTime)) {
                feasible = false;
                reason = "Estimated arrival exceeds food safety deadline";
            } else if ("DELIVERY".equals(best.stopType)) {
                AvailabilityService.WindowCheckResult win = availabilityService
                    .evaluateOrganizationAvailability(best.task.res.getRecipientOrgId(), curTime);
                if (!win.open()) {
                    feasible = false;
                    reason = win.reason();
                }
            }

            best.estimatedArrival = curTime;
            best.feasible = feasible;
            best.infeasibleReason = reason;
            ordered.add(best);

            if ("PICKUP".equals(best.stopType)) {
                pickedUp.add(best.task.pickup.getId());
            } else {
                delivered.add(best.task.pickup.getId());
            }
        }

        double distSaved = Math.max(0.0, baselineKm - totalKm);
        int timeSaved = Math.max(0, baselineMin - totalMin);

        RoutePlanEntity plan = new RoutePlanEntity();
        plan.setVolunteerUserId(user.userId());
        plan.setTotalDistanceKm(BigDecimal.valueOf(totalKm).setScale(2, RoundingMode.HALF_UP));
        plan.setBaselineDistanceKm(BigDecimal.valueOf(baselineKm).setScale(2, RoundingMode.HALF_UP));
        plan.setDistanceSavedKm(BigDecimal.valueOf(distSaved).setScale(2, RoundingMode.HALF_UP));
        plan.setEstimatedDurationMin(totalMin);
        plan.setBaselineDurationMin(baselineMin);
        plan.setTimeSavedMin(timeSaved);
        plan.setRoutingProvider(provider);
        plan.setEstimatedOnly(estimatedOnly);
        plan.setCreatedAt(now);
        plan = routePlanRepository.save(plan);

        List<RouteStopEntity> savedStops = new ArrayList<>();
        for (int i = 0; i < ordered.size(); i++) {
            CandidateStop cs = ordered.get(i);
            RouteStopEntity stop = new RouteStopEntity();
            stop.setRoutePlanId(plan.getId());
            stop.setStopOrder(i + 1);
            stop.setPickupId(cs.task.pickup.getId());
            stop.setStopType(cs.stopType);
            stop.setLabel(cs.label);
            stop.setLatitude(BigDecimal.valueOf(cs.lat).setScale(7, RoundingMode.HALF_UP));
            stop.setLongitude(BigDecimal.valueOf(cs.lng).setScale(7, RoundingMode.HALF_UP));
            stop.setEstimatedArrival(cs.estimatedArrival);
            stop.setFeasible(cs.feasible);
            stop.setInfeasibleReason(cs.infeasibleReason);
            savedStops.add(routeStopRepository.save(stop));
        }

        return toDto(plan, savedStops);
    }

    @Transactional(readOnly = true)
    public List<RoutePlanDto> listMyRoutes(AuthenticatedUser user) {
        if (user.role() != UserRole.VOLUNTEER) {
            throw ApiException.forbidden("VOLUNTEER_REQUIRED", "Only volunteers can view their routes");
        }
        return routePlanRepository.findByVolunteerUserIdOrderByCreatedAtDesc(user.userId()).stream()
            .map(p -> toDto(p, routeStopRepository.findByRoutePlanIdOrderByStopOrderAsc(p.getId())))
            .toList();
    }

    @Transactional(readOnly = true)
    public RoutePlanDto getMyRoute(AuthenticatedUser user, Long routeId) {
        if (user.role() != UserRole.VOLUNTEER) {
            throw ApiException.forbidden("VOLUNTEER_REQUIRED", "Only volunteers can view their routes");
        }
        RoutePlanEntity plan = routePlanRepository.findByIdAndVolunteerUserId(routeId, user.userId())
            .orElseThrow(() -> ApiException.notFound("Route plan not found"));
        return toDto(plan, routeStopRepository.findByRoutePlanIdOrderByStopOrderAsc(plan.getId()));
    }

    private RoutePlanDto toDto(RoutePlanEntity p, List<RouteStopEntity> stops) {
        return new RoutePlanDto(
            p.getId(),
            p.getTotalDistanceKm(),
            p.getBaselineDistanceKm(),
            p.getDistanceSavedKm(),
            p.getEstimatedDurationMin(),
            p.getBaselineDurationMin(),
            p.getTimeSavedMin(),
            p.getRoutingProvider(),
            p.isEstimatedOnly(),
            p.getCreatedAt(),
            stops,
            p.isEstimatedOnly()
                ? "Straight-line Haversine estimate (OSRM routing disabled/unavailable). Not confirmed road travel time."
                : "Road distance and duration estimated via OSRM."
        );
    }

    private record TaskPair(
        PickupEntity pickup,
        ReservationEntity res,
        FoodListingEntity listing,
        OrganizationEntity donorOrg,
        OrganizationEntity recOrg,
        double dLat,
        double dLng,
        double rLat,
        double rLng
    ) {}

    private static class CandidateStop {
        final TaskPair task;
        final String stopType;
        final String label;
        final double lat;
        final double lng;
        Instant estimatedArrival;
        boolean feasible = true;
        String infeasibleReason;

        CandidateStop(TaskPair task, String stopType, String label, double lat, double lng) {
            this.task = task;
            this.stopType = stopType;
            this.label = label;
            this.lat = lat;
            this.lng = lng;
        }
    }

    public record RoutePlanDto(
        Long id,
        BigDecimal totalDistanceKm,
        BigDecimal baselineDistanceKm,
        BigDecimal distanceSavedKm,
        int estimatedDurationMin,
        int baselineDurationMin,
        int timeSavedMin,
        String routingProvider,
        boolean estimatedOnly,
        Instant createdAt,
        List<RouteStopEntity> stops,
        String routingDisclaimer
    ) {}
}

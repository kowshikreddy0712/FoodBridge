package com.foodbridge.discovery;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.auth.UserRole;
import com.foodbridge.common.api.ApiException;
import com.foodbridge.common.config.FoodBridgeProperties;
import com.foodbridge.organization.OrganizationEntity;
import com.foodbridge.organization.OrganizationPolicy;
import com.foodbridge.organization.OrganizationRepository;
import com.foodbridge.organization.OrganizationType;
import com.foodbridge.organization.VerificationStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SmartDiscoveryService {
    public static final String DISCLAIMER =
        "Lower restaurant demand indicates a potential opportunity. Food availability is not confirmed.";

    private final OrganizationRepository organizationRepository;
    private final RestaurantOrderStatRepository orderStatRepository;
    private final OrganizationPolicy organizationPolicy;
    private final FoodBridgeProperties properties;
    private final Clock clock;

    @Transactional(readOnly = true)
    public DiscoveryResponse discover(AuthenticatedUser user, String q, String area,
                                      Double maxDistanceKm, String sort) {
        if (user.role() != UserRole.RECIPIENT) {
            throw ApiException.forbidden("RECIPIENT_REQUIRED",
                "Smart Restaurant Discovery is exclusively available to recipient organizations");
        }
        OrganizationEntity recipientOrg = organizationPolicy.requireUserOrganization(
            user.userId(), OrganizationType.RECIPIENT_ORG);

        Instant now = clock.instant();
        LocalTime nowTime = now.atZone(ZoneOffset.UTC).toLocalTime();
        List<OrganizationEntity> donors = organizationRepository
            .findByTypeAndVerificationStatus(OrganizationType.DONOR_ORG, VerificationStatus.APPROVED);

        Map<Long, RestaurantOrderStatEntity> latestStatByDonor = new HashMap<>();
        if (!donors.isEmpty()) {
            List<Long> donorIds = donors.stream()
                .map(OrganizationEntity::getId)
                .collect(Collectors.toList());
            for (RestaurantOrderStatEntity stat : orderStatRepository
                .findByDonorOrgIdInOrderByRecordedAtDesc(donorIds)) {
                latestStatByDonor.putIfAbsent(stat.getDonorOrgId(), stat);
            }
        }

        List<RestaurantRecommendation> items = new ArrayList<>();
        for (OrganizationEntity org : donors) {
            if (q != null && !q.isBlank() && !org.getName().toLowerCase().contains(q.trim().toLowerCase())) {
                continue;
            }
            if (area != null && !area.isBlank() && (org.getServiceArea() == null
                || !org.getServiceArea().toLowerCase().contains(area.trim().toLowerCase()))) {
                continue;
            }

            RestaurantOrderStatEntity stat = latestStatByDonor.get(org.getId());

            Double distanceKm = computeDistanceKm(recipientOrg, org);
            if (maxDistanceKm != null && distanceKm != null && distanceKm > maxDistanceKm) {
                continue;
            }

            items.add(scoreRestaurant(org, stat, distanceKm, nowTime));
        }

        Comparator<RestaurantRecommendation> comparator = switch (sort == null ? "score" : sort.toLowerCase()) {
            case "distance" -> Comparator.comparing(
                r -> r.distanceKm() != null ? r.distanceKm() : Double.MAX_VALUE);
            case "shortfall" -> Comparator.comparingDouble(RestaurantRecommendation::demandShortfallPct).reversed();
            default -> Comparator.comparingDouble(RestaurantRecommendation::recommendationScore).reversed();
        };
        items.sort(comparator);

        return new DiscoveryResponse(
            items,
            DISCLAIMER,
            new ScoreWeights(
                properties.getDiscovery().getDemandWeight(),
                properties.getDiscovery().getProximityWeight(),
                properties.getDiscovery().getClosingTimeWeight()
            )
        );
    }

    @Transactional(readOnly = true)
    public RestaurantRecommendation getById(AuthenticatedUser user, Long orgId) {
        if (user.role() != UserRole.RECIPIENT) {
            throw ApiException.forbidden("RECIPIENT_REQUIRED",
                "Smart Restaurant Discovery is exclusively available to recipient organizations");
        }
        OrganizationEntity recipientOrg = organizationPolicy.requireUserOrganization(
            user.userId(), OrganizationType.RECIPIENT_ORG);
        OrganizationEntity org = organizationRepository.findById(orgId)
            .filter(o -> o.getType() == OrganizationType.DONOR_ORG
                && o.getVerificationStatus() == VerificationStatus.APPROVED)
            .orElseThrow(() -> ApiException.notFound("Restaurant organization not found"));

        RestaurantOrderStatEntity stat = orderStatRepository
            .findFirstByDonorOrgIdOrderByRecordedAtDesc(org.getId())
            .orElse(null);
        LocalTime nowTime = clock.instant().atZone(ZoneOffset.UTC).toLocalTime();
        return scoreRestaurant(org, stat, computeDistanceKm(recipientOrg, org), nowTime);
    }

    public RestaurantRecommendation scoreRestaurant(OrganizationEntity org, RestaurantOrderStatEntity stat,
                                                    Double distanceKm, LocalTime nowTime) {
        double shortfallPct = 0.0;
        String demandIndicator = "INSUFFICIENT_DATA";
        LocalTime closingTime = LocalTime.of(22, 0);
        Instant lastUpdated = org.getUpdatedAt();
        boolean simulated = true;

        if (stat != null) {
            closingTime = stat.getClosingTime();
            lastUpdated = stat.getRecordedAt();
            simulated = stat.isSimulatedDemo();
            if (stat.getObservationCount() >= properties.getDiscovery().getMinObservations()
                && stat.getExpectedOrders() != null
                && stat.getExpectedOrders().compareTo(BigDecimal.ZERO) > 0) {
                double expected = stat.getExpectedOrders().doubleValue();
                double actual = stat.getActualOrders().doubleValue();
                shortfallPct = Math.max(0.0, ((expected - actual) / expected) * 100.0);
                shortfallPct = Math.round(shortfallPct * 10.0) / 10.0;
                if (shortfallPct >= 35.0) {
                    demandIndicator = "HIGH_SURPLUS_LIKELIHOOD";
                } else if (shortfallPct >= 15.0) {
                    demandIndicator = "MODERATE_SHORTFALL";
                } else {
                    demandIndicator = "NORMAL_DEMAND";
                }
            }
        }

        double normDemand = Math.min(1.0, shortfallPct / 100.0);
        double maxDist = properties.getDiscovery().getMaxDistanceKm();
        double normProximity = distanceKm == null ? 0.5
            : Math.max(0.0, 1.0 - Math.min(distanceKm, maxDist) / maxDist);

        long minsToClose = Duration.between(nowTime, closingTime).toMinutes();
        if (minsToClose < 0) minsToClose += 1440;
        // Closer to closing (within 3 hours = 180 min) scores higher
        double normClosing = Math.max(0.0, 1.0 - Math.min(minsToClose, 360.0) / 360.0);

        double score = (normDemand * properties.getDiscovery().getDemandWeight()
            + normProximity * properties.getDiscovery().getProximityWeight()
            + normClosing * properties.getDiscovery().getClosingTimeWeight()) * 100.0;
        score = Math.round(score * 10.0) / 10.0;

        return new RestaurantRecommendation(
            org.getId(),
            org.getName(),
            org.getServiceArea(),
            org.getLatitude(),
            org.getLongitude(),
            distanceKm,
            demandIndicator,
            shortfallPct,
            closingTime.toString(),
            score,
            org.isContactDisclosureAuthorized() ? org.getContact() : null,
            org.isContactDisclosureAuthorized(),
            simulated,
            lastUpdated,
            DISCLAIMER
        );
    }

    private Double computeDistanceKm(OrganizationEntity a, OrganizationEntity b) {
        if (a.getLatitude() == null || a.getLongitude() == null
            || b.getLatitude() == null || b.getLongitude() == null) {
            return null;
        }
        double lat1 = Math.toRadians(a.getLatitude().doubleValue());
        double lon1 = Math.toRadians(a.getLongitude().doubleValue());
        double lat2 = Math.toRadians(b.getLatitude().doubleValue());
        double lon2 = Math.toRadians(b.getLongitude().doubleValue());
        double dLat = lat2 - lat1;
        double dLon = lon2 - lon1;
        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2)
            + Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double km = 6371.0 * 2 * Math.atan2(Math.sqrt(h), Math.sqrt(1 - h));
        return Math.round(km * 100.0) / 100.0;
    }

    public record ScoreWeights(double demandWeight, double proximityWeight, double closingTimeWeight) {}

    public record DiscoveryResponse(
        List<RestaurantRecommendation> restaurants,
        String disclaimer,
        ScoreWeights weights
    ) {}

    public record RestaurantRecommendation(
        Long id,
        String name,
        String approximateLocation,
        BigDecimal latitude,
        BigDecimal longitude,
        Double distanceKm,
        String demandIndicator,
        double demandShortfallPct,
        String closingTime,
        double recommendationScore,
        String contact,
        boolean contactDisclosed,
        boolean simulatedData,
        Instant lastUpdatedAt,
        String disclaimer
    ) {}
}

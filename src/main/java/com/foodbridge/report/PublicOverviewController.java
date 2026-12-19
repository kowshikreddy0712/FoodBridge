package com.foodbridge.report;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.foodbridge.listing.AllergenStatus;
import com.foodbridge.listing.FoodListingRepository;
import com.foodbridge.listing.ListingStatus;
import com.foodbridge.listing.ListingUnit;
import com.foodbridge.organization.OrganizationRepository;
import com.foodbridge.organization.VerificationStatus;
import com.foodbridge.reservation.ReservationRepository;
import com.foodbridge.reservation.ReservationStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicOverviewController {
    private final FoodListingRepository listingRepository;
    private final ReservationRepository reservationRepository;
    private final OrganizationRepository organizationRepository;
    private final Clock clock;

    @GetMapping("/overview")
    @Transactional(readOnly = true)
    public ResponseEntity<PublicOverviewDto> overview() {
        Instant now = clock.instant();
        List<PublicListingPreview> previews = listingRepository
            .findAvailableForPreview(ListingStatus.AVAILABLE, now, PageRequest.of(0, 6)).stream()
            .map(l -> new PublicListingPreview(
                l.getId(),
                l.getTitle(),
                l.getCategory(),
                l.getAvailableQty(),
                l.getUnit(),
                l.getPickupArea(),
                l.getExpiryAt(),
                l.getAllergenStatus(),
                l.getPhotoUrl(),
                urgencyLevel(now, l.getExpiryAt())
            ))
            .toList();

        long publishedCount = listingRepository.countByPublishedAtIsNotNull();

        Map<ListingUnit, BigDecimal> verifiedByUnit = new EnumMap<>(ListingUnit.class);
        long totalVerified = 0;
        for (Object[] row : reservationRepository.summarizeVerifiedByUnit(ReservationStatus.VERIFIED)) {
            ListingUnit unit = (ListingUnit) row[0];
            long count = ((Number) row[1]).longValue();
            BigDecimal qty = row[2] instanceof BigDecimal decimals
                ? decimals : new BigDecimal(String.valueOf(row[2]));
            totalVerified += count;
            verifiedByUnit.merge(unit, qty, BigDecimal::add);
        }

        long approvedOrgs = organizationRepository.countByVerificationStatus(VerificationStatus.APPROVED);

        return ResponseEntity.ok(new PublicOverviewDto(
            publishedCount,
            totalVerified,
            approvedOrgs,
            verifiedByUnit,
            previews
        ));
    }

    private String urgencyLevel(Instant now, Instant expiryAt) {
        long minutes = Duration.between(now, expiryAt).toMinutes();
        if (minutes <= 120) return "CRITICAL";
        if (minutes <= 360) return "HIGH";
        if (minutes <= 1440) return "MEDIUM";
        return "NORMAL";
    }

    public record PublicOverviewDto(
        long totalListingsPublished,
        long totalVerifiedDonations,
        long verifiedOrganizationsCount,
        Map<ListingUnit, BigDecimal> verifiedQuantityByUnit,
        List<PublicListingPreview> availablePreview
    ) {}

    public record PublicListingPreview(
        Long id,
        String title,
        String category,
        BigDecimal availableQty,
        ListingUnit unit,
        String pickupArea,
        Instant expiryAt,
        AllergenStatus allergenStatus,
        String photoUrl,
        String urgencyLevel
    ) {}
}

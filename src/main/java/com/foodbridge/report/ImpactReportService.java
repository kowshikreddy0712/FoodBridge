package com.foodbridge.report;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.auth.UserRole;
import com.foodbridge.common.api.ApiException;
import com.foodbridge.common.config.FoodBridgeProperties;
import com.foodbridge.listing.FoodListingEntity;
import com.foodbridge.listing.FoodListingRepository;
import com.foodbridge.listing.ListingStatus;
import com.foodbridge.listing.ListingUnit;
import com.foodbridge.organization.OrganizationMemberRepository;
import com.foodbridge.pickup.PickupEntity;
import com.foodbridge.pickup.PickupRepository;
import com.foodbridge.pickup.PickupStatus;
import com.foodbridge.report.dto.ImpactReportDto;
import com.foodbridge.reservation.ReservationEntity;
import com.foodbridge.reservation.ReservationRepository;
import com.foodbridge.reservation.ReservationStatus;
import com.foodbridge.verification.DonationVerificationEntity;
import com.foodbridge.verification.DonationVerificationRepository;
import com.foodbridge.verification.VerificationPartyStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ImpactReportService {
    private final FoodListingRepository listingRepository;
    private final ReservationRepository reservationRepository;
    private final PickupRepository pickupRepository;
    private final DonationVerificationRepository verificationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final FoodBridgeProperties properties;
    private final Clock clock;

    @Transactional(readOnly = true)
    public ImpactReportDto buildReport(AuthenticatedUser user, Instant fromParam, Instant toParam,
                                       String category, Long requestedOrgId) {
        if (user.role() == UserRole.VOLUNTEER) {
            throw ApiException.forbidden("ORG_MEMBER_REQUIRED",
                "Impact reports are available to organization members and administrators");
        }
        Instant now = clock.instant();
        Instant to = toParam != null ? toParam : now;
        Instant from = fromParam != null ? fromParam : to.minus(30, ChronoUnit.DAYS);
        if (from.isAfter(to)) {
            throw ApiException.badRequest("INVALID_DATE_RANGE", "'from' must not be after 'to'");
        }

        Long scopedOrgId = resolveScopedOrgId(user, requestedOrgId);
        List<FoodListingEntity> scopedListings;
        List<ReservationEntity> scopedReservations;
        Map<Long, FoodListingEntity> listingById;

        if (user.role() == UserRole.RECIPIENT) {
            List<ReservationEntity> recipientReservations =
                reservationRepository.findByRecipientOrgIdOrderByCreatedAtDesc(scopedOrgId);
            Set<Long> listingIds = recipientReservations.stream()
                .map(ReservationEntity::getListingId)
                .collect(Collectors.toSet());
            listingById = listingIds.isEmpty() ? Map.of()
                : listingRepository.findAllById(listingIds).stream()
                    .collect(Collectors.toMap(FoodListingEntity::getId, Function.identity()));
            scopedListings = List.of();
            scopedReservations = recipientReservations.stream()
                .filter(r -> {
                    FoodListingEntity l = listingById.get(r.getListingId());
                    return l != null && matchesCategory(l, category);
                })
                .toList();
        } else if (user.role() == UserRole.DONOR) {
            List<FoodListingEntity> donorListings = listingRepository.findByDonorOrgId(scopedOrgId);
            listingById = donorListings.stream()
                .collect(Collectors.toMap(FoodListingEntity::getId, Function.identity()));
            scopedListings = donorListings.stream()
                .filter(l -> matchesCategory(l, category))
                .toList();
            scopedReservations = reservationRepository.findByDonorOrgId(scopedOrgId).stream()
                .filter(r -> {
                    FoodListingEntity l = listingById.get(r.getListingId());
                    return l != null && matchesCategory(l, category);
                })
                .toList();
        } else {
            List<FoodListingEntity> allListings = listingRepository.findAll();
            listingById = allListings.stream()
                .collect(Collectors.toMap(FoodListingEntity::getId, Function.identity()));
            scopedListings = allListings.stream()
                .filter(l -> matchesCategory(l, category))
                .filter(l -> scopedOrgId == null || Objects.equals(l.getDonorOrgId(), scopedOrgId))
                .toList();
            scopedReservations = reservationRepository.findAll().stream()
                .filter(r -> {
                    FoodListingEntity l = listingById.get(r.getListingId());
                    if (l == null || !matchesCategory(l, category)) {
                        return false;
                    }
                    if (scopedOrgId == null) {
                        return true;
                    }
                    return Objects.equals(l.getDonorOrgId(), scopedOrgId)
                        || Objects.equals(r.getRecipientOrgId(), scopedOrgId);
                })
                .toList();
        }

        Set<Long> scopedReservationIds = scopedReservations.stream()
            .map(ReservationEntity::getId)
            .collect(Collectors.toSet());
        List<PickupEntity> scopedPickups = scopedReservationIds.isEmpty() ? List.of()
            : pickupRepository.findByReservationIdIn(scopedReservationIds);
        Map<Long, PickupEntity> pickupByReservation = new LinkedHashMap<>();
        for (PickupEntity p : scopedPickups) {
            pickupByReservation.put(p.getReservationId(), p);
        }

        Set<Long> scopedPickupIds = scopedPickups.stream()
            .map(PickupEntity::getId)
            .collect(Collectors.toSet());
        List<DonationVerificationEntity> scopedVerifications = scopedPickupIds.isEmpty() ? List.of()
            : verificationRepository.findByPickupIdIn(scopedPickupIds);
        Map<Long, DonationVerificationEntity> verificationByPickup = new LinkedHashMap<>();
        for (DonationVerificationEntity v : scopedVerifications) {
            verificationByPickup.put(v.getPickupId(), v);
        }

        Map<ListingUnit, UnitAccumulator> byUnit = new EnumMap<>(ListingUnit.class);
        Map<String, CategoryAccumulator> byCategory = new LinkedHashMap<>();
        Map<LocalDate, DailyAccumulator> daily = new TreeMap<>();

        long listingsPublishedCount = 0;
        long expiredListingsCount = 0;
        long draftListings = 0, availableListings = 0, expiredListingsTotal = 0, cancelledListings = 0;

        for (FoodListingEntity l : scopedListings) {
            if (user.role() != UserRole.RECIPIENT) {
                switch (l.getStatus()) {
                    case DRAFT -> draftListings++;
                    case AVAILABLE -> availableListings++;
                    case EXPIRED -> expiredListingsTotal++;
                    case CANCELLED -> cancelledListings++;
                }
            }

            if (l.getPublishedAt() != null && inRange(l.getPublishedAt(), from, to)
                && user.role() != UserRole.RECIPIENT) {
                listingsPublishedCount++;
                UnitAccumulator acc = byUnit.computeIfAbsent(l.getUnit(), u -> new UnitAccumulator());
                acc.listed = acc.listed.add(l.getQuantity());
                byCategory.computeIfAbsent(l.getCategory() + "|" + l.getUnit(),
                    k -> new CategoryAccumulator(l.getCategory(), l.getUnit()))
                    .listed = byCategory.get(l.getCategory() + "|" + l.getUnit()).listed.add(l.getQuantity());
                LocalDate day = l.getPublishedAt().atZone(ZoneOffset.UTC).toLocalDate();
                daily.computeIfAbsent(day, d -> new DailyAccumulator()).listed =
                    daily.get(day).listed.add(l.getQuantity());
            }

            if (l.getStatus() == ListingStatus.EXPIRED && l.getExpiredAt() != null
                && inRange(l.getExpiredAt(), from, to) && user.role() != UserRole.RECIPIENT) {
                expiredListingsCount++;
                UnitAccumulator acc = byUnit.computeIfAbsent(l.getUnit(), u -> new UnitAccumulator());
                acc.expired = acc.expired.add(l.getAvailableQty());
            }
        }

        long reservationsCount = 0;
        long completedPickups = 0;
        long verifiedDonationsCount = 0;
        long disputedDonationsCount = 0;
        long overdueVerificationsCount = 0;
        long resReserved = 0, resPickupConfirmed = 0, resCollected = 0, resVerified = 0, resDisputed = 0;
        List<Long> collectionDurationsMinutes = new ArrayList<>();
        List<ImpactReportDto.DiscrepancyItem> discrepancyItems = new ArrayList<>();

        Instant overdueCutoff = now.minus(properties.getWorkflow().getVerificationWindowHours(), ChronoUnit.HOURS);

        for (ReservationEntity r : scopedReservations) {
            FoodListingEntity l = listingById.get(r.getListingId());
            if (l == null) {
                continue;
            }
            PickupEntity pickup = pickupByReservation.get(r.getId());
            DonationVerificationEntity verification = pickup != null
                ? verificationByPickup.get(pickup.getId()) : null;

            switch (r.getStatus()) {
                case RESERVED -> resReserved++;
                case PICKUP_CONFIRMED -> resPickupConfirmed++;
                case COLLECTED -> resCollected++;
                case VERIFIED -> resVerified++;
                case DISPUTED -> resDisputed++;
                default -> {}
            }

            if (inRange(r.getCreatedAt(), from, to)) {
                if (r.getStatus() != ReservationStatus.CANCELLED && r.getStatus() != ReservationStatus.EXPIRED) {
                    reservationsCount++;
                    UnitAccumulator acc = byUnit.computeIfAbsent(l.getUnit(), u -> new UnitAccumulator());
                    acc.reserved = acc.reserved.add(r.getRequestedQty());
                }
                if (r.getStatus() == ReservationStatus.EXPIRED) {
                    UnitAccumulator acc = byUnit.computeIfAbsent(l.getUnit(), u -> new UnitAccumulator());
                    acc.unfulfilled = acc.unfulfilled.add(r.getRequestedQty());
                }
            }

            if (pickup != null && pickup.getStatus() == PickupStatus.COLLECTED
                && pickup.getCollectedAt() != null && inRange(pickup.getCollectedAt(), from, to)) {
                completedPickups++;
                long mins = Math.max(0, Duration.between(r.getCreatedAt(), pickup.getCollectedAt()).toMinutes());
                collectionDurationsMinutes.add(mins);
            }

            if (r.getStatus() == ReservationStatus.VERIFIED && r.getVerifiedAt() != null
                && inRange(r.getVerifiedAt(), from, to) && r.getVerifiedQty() != null) {
                verifiedDonationsCount++;
                UnitAccumulator acc = byUnit.computeIfAbsent(l.getUnit(), u -> new UnitAccumulator());
                acc.verified = acc.verified.add(r.getVerifiedQty());
                BigDecimal leftover = r.getRequestedQty().subtract(r.getVerifiedQty()).max(BigDecimal.ZERO);
                acc.unfulfilled = acc.unfulfilled.add(leftover);

                String catKey = l.getCategory() + "|" + l.getUnit();
                CategoryAccumulator catAcc = byCategory.computeIfAbsent(catKey,
                    k -> new CategoryAccumulator(l.getCategory(), l.getUnit()));
                catAcc.verified = catAcc.verified.add(r.getVerifiedQty());

                LocalDate day = r.getVerifiedAt().atZone(ZoneOffset.UTC).toLocalDate();
                DailyAccumulator dayAcc = daily.computeIfAbsent(day, d -> new DailyAccumulator());
                dayAcc.verified = dayAcc.verified.add(r.getVerifiedQty());
                dayAcc.verifiedCount++;
            }

            if (r.getStatus() == ReservationStatus.DISPUTED && inRange(r.getUpdatedAt(), from, to)) {
                disputedDonationsCount++;
                UnitAccumulator acc = byUnit.computeIfAbsent(l.getUnit(), u -> new UnitAccumulator());
                acc.disputed = acc.disputed.add(r.getRequestedQty());
            }

            if (r.getStatus() == ReservationStatus.COLLECTED && pickup != null && pickup.getCollectedAt() != null
                && inRange(pickup.getCollectedAt(), from, to)) {
                UnitAccumulator acc = byUnit.computeIfAbsent(l.getUnit(), u -> new UnitAccumulator());
                acc.collectedUnverified = acc.collectedUnverified.add(r.getRequestedQty());
                if (pickup.getCollectedAt().isBefore(overdueCutoff)) {
                    overdueVerificationsCount++;
                }
            }

            if (verification != null && (verification.getVerificationStatus() == VerificationPartyStatus.MISMATCHED
                || (verification.getDiscrepancyNote() != null && !verification.getDiscrepancyNote().isBlank()))
                && inRange(verification.getUpdatedAt(), from, to)) {
                discrepancyItems.add(new ImpactReportDto.DiscrepancyItem(
                    pickup.getId(),
                    r.getId(),
                    l.getTitle(),
                    l.getUnit(),
                    r.getRequestedQty(),
                    verification.getDonorConfirmedQty(),
                    verification.getRecipientConfirmedQty(),
                    verification.getDiscrepancyNote(),
                    verification.getVerificationStatus().name()
                ));
            }
        }

        Double avgCollectionMinutes = collectionDurationsMinutes.isEmpty() ? null
            : collectionDurationsMinutes.stream().mapToLong(Long::longValue).average().orElse(0.0);

        List<ImpactReportDto.UnitMetrics> unitMetrics = byUnit.entrySet().stream()
            .map(entry -> {
                ListingUnit unit = entry.getKey();
                UnitAccumulator a = entry.getValue();
                Double factor = properties.getImpact().getMealsPerUnit().get(unit.name());
                Double estimatedMeals = factor != null
                    ? a.verified.doubleValue() * factor : null;
                String assumption = factor != null
                    ? "Estimated only (" + factor + " meals per " + unit.name()
                        + "); never treated as verified redistribution."
                    : null;
                return new ImpactReportDto.UnitMetrics(
                    unit, a.listed, a.reserved, a.verified, a.disputed,
                    a.collectedUnverified, a.expired, a.unfulfilled,
                    estimatedMeals, assumption);
            })
            .toList();

        List<ImpactReportDto.CategoryMetrics> categoryMetrics = byCategory.values().stream()
            .map(c -> new ImpactReportDto.CategoryMetrics(c.category, c.unit, c.listed, c.verified))
            .toList();

        List<ImpactReportDto.DailyTrendPoint> trend = daily.entrySet().stream()
            .map(e -> new ImpactReportDto.DailyTrendPoint(
                e.getKey().toString(), e.getValue().listed, e.getValue().verified, e.getValue().verifiedCount))
            .toList();

        return new ImpactReportDto(
            from,
            to,
            scopedOrgId,
            category,
            new ImpactReportDto.SummaryMetrics(
                listingsPublishedCount,
                reservationsCount,
                completedPickups,
                verifiedDonationsCount,
                disputedDonationsCount,
                overdueVerificationsCount,
                expiredListingsCount,
                avgCollectionMinutes
            ),
            unitMetrics,
            new ImpactReportDto.StatusFunnel(
                draftListings, availableListings, expiredListingsTotal, cancelledListings,
                resReserved, resPickupConfirmed, resCollected, resVerified, resDisputed
            ),
            categoryMetrics,
            trend,
            discrepancyItems,
            "SDG 2 & SDG 12 alignment: only two-party VERIFIED handover quantities count toward redistributed impact. Listed, reserved, expired, and disputed quantities are tracked separately."
        );
    }

    @Transactional(readOnly = true)
    public byte[] exportCsv(AuthenticatedUser user, Instant from, Instant to, String category, Long orgId) {
        ImpactReportDto report = buildReport(user, from, to, category, orgId);
        StringBuilder sb = new StringBuilder();
        sb.append("FoodBridge Verified Impact Report\n");
        sb.append("From,").append(report.from()).append(",To,").append(report.to()).append('\n');
        sb.append("Listings Published,").append(report.summary().listingsPublishedCount())
            .append(",Completed Pickups,").append(report.summary().completedPickups())
            .append(",Verified Donations,").append(report.summary().verifiedDonationsCount())
            .append(",Disputed Donations,").append(report.summary().disputedDonationsCount())
            .append(",Avg Time To Collection (min),")
            .append(report.summary().averageTimeToCollectionMinutes() != null
                ? String.format("%.1f", report.summary().averageTimeToCollectionMinutes()) : "N/A")
            .append("\n\n");

        sb.append("Unit,ListedQty,ReservedQty,VerifiedQty,DisputedQty,CollectedUnverifiedQty,ExpiredQty,UnfulfilledQty,EstimatedMeals\n");
        for (ImpactReportDto.UnitMetrics u : report.byUnit()) {
            sb.append(u.unit()).append(',')
                .append(u.listedQty()).append(',')
                .append(u.reservedQty()).append(',')
                .append(u.verifiedQty()).append(',')
                .append(u.disputedQty()).append(',')
                .append(u.collectedUnverifiedQty()).append(',')
                .append(u.expiredQty()).append(',')
                .append(u.unfulfilledQty()).append(',')
                .append(u.estimatedMeals() != null ? u.estimatedMeals() : "Not configured")
                .append('\n');
        }

        if (!report.discrepancies().isEmpty()) {
            sb.append("\nDiscrepancies\n");
            sb.append("PickupId,ReservationId,ListingTitle,Unit,RequestedQty,DonorConfirmedQty,RecipientConfirmedQty,Status,DiscrepancyNote\n");
            for (ImpactReportDto.DiscrepancyItem d : report.discrepancies()) {
                sb.append(d.pickupId()).append(',')
                    .append(d.reservationId()).append(',')
                    .append(csvEscape(d.listingTitle())).append(',')
                    .append(d.unit()).append(',')
                    .append(d.requestedQty()).append(',')
                    .append(d.donorConfirmedQty()).append(',')
                    .append(d.recipientConfirmedQty()).append(',')
                    .append(d.status()).append(',')
                    .append(csvEscape(d.discrepancyNote()))
                    .append('\n');
            }
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private Long resolveScopedOrgId(AuthenticatedUser user, Long requestedOrgId) {
        if (user.role() == UserRole.ADMIN) {
            return requestedOrgId;
        }
        Long userOrgId = memberRepository.findFirstByIdUserId(user.userId())
            .map(m -> m.getId().getOrgId())
            .orElseThrow(() -> ApiException.forbidden("NO_ORGANIZATION", "User has no organization"));
        if (requestedOrgId != null && !Objects.equals(requestedOrgId, userOrgId)) {
            throw ApiException.notFound("Organization not found");
        }
        return userOrgId;
    }

    private boolean matchesCategory(FoodListingEntity l, String category) {
        return category == null || category.isBlank()
            || l.getCategory().equalsIgnoreCase(category.trim());
    }

    private boolean inRange(Instant instant, Instant from, Instant to) {
        return instant != null && !instant.isBefore(from) && !instant.isAfter(to);
    }

    private String csvEscape(String value) {
        if (value == null) {
            return "";
        }
        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }

    private static class UnitAccumulator {
        BigDecimal listed = BigDecimal.ZERO;
        BigDecimal reserved = BigDecimal.ZERO;
        BigDecimal verified = BigDecimal.ZERO;
        BigDecimal disputed = BigDecimal.ZERO;
        BigDecimal collectedUnverified = BigDecimal.ZERO;
        BigDecimal expired = BigDecimal.ZERO;
        BigDecimal unfulfilled = BigDecimal.ZERO;
    }

    private static class CategoryAccumulator {
        final String category;
        final ListingUnit unit;
        BigDecimal listed = BigDecimal.ZERO;
        BigDecimal verified = BigDecimal.ZERO;

        CategoryAccumulator(String category, ListingUnit unit) {
            this.category = category;
            this.unit = unit;
        }
    }

    private static class DailyAccumulator {
        BigDecimal listed = BigDecimal.ZERO;
        BigDecimal verified = BigDecimal.ZERO;
        long verifiedCount = 0;
    }
}

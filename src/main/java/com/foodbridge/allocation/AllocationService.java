package com.foodbridge.allocation;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.availability.AvailabilityService;
import com.foodbridge.common.api.ApiException;
import com.foodbridge.feasibility.FeasibilityStatus;
import com.foodbridge.feasibility.RescueFeasibilityService;
import com.foodbridge.listing.FoodListingEntity;
import com.foodbridge.listing.FoodListingRepository;
import com.foodbridge.organization.OrganizationEntity;
import com.foodbridge.organization.OrganizationRepository;
import com.foodbridge.organization.VerificationStatus;
import com.foodbridge.request.FoodRequestEntity;
import com.foodbridge.request.FoodRequestRepository;
import com.foodbridge.request.FoodRequestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AllocationService {
    private final FoodListingRepository listingRepository;
    private final FoodRequestRepository requestRepository;
    private final OrganizationRepository organizationRepository;
    private final AvailabilityService availabilityService;
    private final RescueFeasibilityService feasibilityService;

    @Transactional(readOnly = true)
    public AllocationPlanDto recommendSplits(AuthenticatedUser user, Long listingId) {
        FoodListingEntity listing = listingRepository.findById(listingId)
            .orElseThrow(() -> ApiException.notFound("Listing not found"));

        BigDecimal remainingAvailable = listing.getAvailableQty();
        List<FoodRequestEntity> openRequests = requestRepository.findByStatusInOrderByNeededByAsc(
            List.of(FoodRequestStatus.OPEN, FoodRequestStatus.PARTIALLY_FULFILLED));

        // Sort by urgency (CRITICAL -> HIGH -> MEDIUM -> LOW) then neededBy
        openRequests.sort(Comparator
            .comparingInt((FoodRequestEntity r) -> urgencyWeight(r.getUrgency().name()))
            .reversed()
            .thenComparing(FoodRequestEntity::getNeededBy));

        List<RecommendedSplit> recommendations = new ArrayList<>();
        List<ExcludedRecipient> excluded = new ArrayList<>();
        BigDecimal totalAllocated = BigDecimal.ZERO;

        for (FoodRequestEntity req : openRequests) {
            OrganizationEntity recOrg = organizationRepository.findById(req.getRecipientOrgId()).orElse(null);
            String recName = recOrg != null ? recOrg.getName() : "Recipient #" + req.getRecipientOrgId();

            if (recOrg == null || recOrg.getVerificationStatus() != VerificationStatus.APPROVED) {
                excluded.add(new ExcludedRecipient(req.getRecipientOrgId(), recName, req.getId(),
                    "Recipient organization is not APPROVED"));
                continue;
            }
            if (req.getUnit() != listing.getUnit()) {
                excluded.add(new ExcludedRecipient(recOrg.getId(), recName, req.getId(),
                    "Incompatible unit: listing is " + listing.getUnit() + ", request is " + req.getUnit()));
                continue;
            }
            if (!req.getFoodCategory().equalsIgnoreCase(listing.getCategory())) {
                excluded.add(new ExcludedRecipient(recOrg.getId(), recName, req.getId(),
                    "Category mismatch (" + req.getFoodCategory() + " vs " + listing.getCategory() + ")"));
                continue;
            }

            RescueFeasibilityService.FeasibilityResult feas = feasibilityService.evaluate(
                new RescueFeasibilityService.FeasibilityRequest(
                    listing.getId(), recOrg.getId(), listing.getExpiryAt(),
                    null, null, null, null, null, null, false));
            if (feas.status() == FeasibilityStatus.INFEASIBLE || feas.status() == FeasibilityStatus.INSUFFICIENT_DATA) {
                excluded.add(new ExcludedRecipient(recOrg.getId(), recName, req.getId(),
                    String.join("; ", feas.reasons())));
                continue;
            }

            AvailabilityService.WindowCheckResult win = availabilityService
                .evaluateOrganizationAvailability(recOrg.getId(), feas.estimatedCompletionTime());
            BigDecimal capacityCap = win.window() != null
                ? win.window().getAvailableCapacity() : req.getRemainingQty();

            if (remainingAvailable.compareTo(BigDecimal.ZERO) <= 0) {
                excluded.add(new ExcludedRecipient(recOrg.getId(), recName, req.getId(),
                    "Remaining listing quantity exhausted by higher-priority allocations"));
                continue;
            }

            BigDecimal unmet = req.getRemainingQty();
            BigDecimal proposed = remainingAvailable.min(unmet).min(capacityCap);
            if (proposed.compareTo(BigDecimal.ZERO) <= 0) {
                excluded.add(new ExcludedRecipient(recOrg.getId(), recName, req.getId(),
                    "Zero available receiving capacity"));
                continue;
            }

            remainingAvailable = remainingAvailable.subtract(proposed);
            totalAllocated = totalAllocated.add(proposed);
            recommendations.add(new RecommendedSplit(
                recOrg.getId(),
                recName,
                req.getId(),
                req.getTitle(),
                unmet,
                proposed,
                listing.getUnit().name(),
                feas.status().name(),
                feas.estimatedCompletionTime()
            ));
        }

        return new AllocationPlanDto(
            listing.getId(),
            listing.getTitle(),
            listing.getAvailableQty(),
            totalAllocated,
            remainingAvailable,
            listing.getUnit().name(),
            recommendations,
            excluded,
            "Recommendations are advisory only and do not create reservations automatically."
        );
    }

    private int urgencyWeight(String urgency) {
        return switch (urgency) {
            case "CRITICAL" -> 4;
            case "HIGH" -> 3;
            case "MEDIUM" -> 2;
            default -> 1;
        };
    }

    public record AllocationPlanDto(
        Long listingId,
        String listingTitle,
        BigDecimal availableQty,
        BigDecimal totalAllocatedQty,
        BigDecimal remainingUnallocatedQty,
        String unit,
        List<RecommendedSplit> recommendations,
        List<ExcludedRecipient> excluded,
        String note
    ) {}

    public record RecommendedSplit(
        Long recipientOrgId,
        String recipientOrgName,
        Long requestId,
        String requestTitle,
        BigDecimal unmetDemandQty,
        BigDecimal proposedQty,
        String unit,
        String feasibilityStatus,
        java.time.Instant estimatedDeliveryTime
    ) {}

    public record ExcludedRecipient(
        Long recipientOrgId,
        String recipientOrgName,
        Long requestId,
        String reason
    ) {}
}

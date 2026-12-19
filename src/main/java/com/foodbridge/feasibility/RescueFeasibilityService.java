package com.foodbridge.feasibility;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import com.foodbridge.availability.AvailabilityService;
import com.foodbridge.availability.VolunteerShiftEntity;
import com.foodbridge.availability.VolunteerShiftRepository;
import com.foodbridge.common.config.FoodBridgeProperties;
import com.foodbridge.listing.FoodListingEntity;
import com.foodbridge.listing.FoodListingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RescueFeasibilityService {
    private final FoodListingRepository listingRepository;
    private final AvailabilityService availabilityService;
    private final VolunteerShiftRepository shiftRepository;
    private final FoodBridgeProperties properties;
    private final Clock clock;

    @Transactional(readOnly = true)
    public FeasibilityResult evaluate(FeasibilityRequest request) {
        Instant now = request.referenceTime() != null ? request.referenceTime() : clock.instant();
        FoodListingEntity listing = request.listingId() != null
            ? listingRepository.findById(request.listingId()).orElse(null)
            : null;

        Instant safeDeadline = request.safeDeadline() != null
            ? request.safeDeadline()
            : (listing != null ? listing.getExpiryAt() : null);

        List<String> reasons = new ArrayList<>();
        if (listing != null) {
            if (listing.getPreparedAt() == null || listing.getStorageNotes() == null
                || listing.getStorageNotes().isBlank()) {
                reasons.add("Missing mandatory food safety disclosures (preparedAt or storageNotes)");
                return new FeasibilityResult(FeasibilityStatus.INSUFFICIENT_DATA, now, null, null, reasons,
                    "Operational feasibility only; not a medical or microbiological safety certification.");
            }
        }
        if (safeDeadline == null) {
            reasons.add("Missing established food safety deadline");
            return new FeasibilityResult(FeasibilityStatus.INSUFFICIENT_DATA, now, null, null, reasons,
                "Operational feasibility only; not a medical or microbiological safety certification.");
        }

        int travelToDonor = request.travelToDonorMinutes() != null
            ? request.travelToDonorMinutes() : properties.getFeasibility().getDefaultTravelMinutes();
        int pickupHandling = request.pickupHandlingMinutes() != null
            ? request.pickupHandlingMinutes() : properties.getFeasibility().getPickupHandlingMinutes();
        int deliveryTravel = request.deliveryTravelMinutes() != null
            ? request.deliveryTravelMinutes() : properties.getFeasibility().getDefaultTravelMinutes();
        int receivingHandling = request.receivingHandlingMinutes() != null
            ? request.receivingHandlingMinutes() : properties.getFeasibility().getReceivingHandlingMinutes();
        int buffer = request.planningBufferMinutes() != null
            ? request.planningBufferMinutes() : properties.getFeasibility().getPlanningBufferMinutes();

        long totalMinutes = (long) travelToDonor + pickupHandling + deliveryTravel + receivingHandling;
        Instant estimatedCompletion = now.plus(totalMinutes, ChronoUnit.MINUTES);
        long remainingMarginMinutes = Duration.between(estimatedCompletion, safeDeadline).toMinutes();

        if (!safeDeadline.isAfter(now)) {
            reasons.add("Food safety deadline has already passed");
            return new FeasibilityResult(FeasibilityStatus.INFEASIBLE, estimatedCompletion, safeDeadline,
                remainingMarginMinutes, reasons,
                "Operational feasibility only; not a medical or microbiological safety certification.");
        }

        if (remainingMarginMinutes < buffer) {
            reasons.add("Remaining planning margin (" + remainingMarginMinutes
                + " min) is below configured safety planning buffer (" + buffer + " min)");
            return new FeasibilityResult(FeasibilityStatus.INFEASIBLE, estimatedCompletion, safeDeadline,
                remainingMarginMinutes, reasons,
                "Operational feasibility only; not a medical or microbiological safety certification.");
        }

        if (request.recipientOrgId() != null) {
            AvailabilityService.WindowCheckResult windowCheck = availabilityService
                .evaluateOrganizationAvailability(request.recipientOrgId(), estimatedCompletion);
            if (!windowCheck.open()) {
                reasons.add(windowCheck.reason());
                return new FeasibilityResult(FeasibilityStatus.INFEASIBLE, estimatedCompletion, safeDeadline,
                    remainingMarginMinutes, reasons,
                    "Operational feasibility only; not a medical or microbiological safety certification.");
            }
        }

        if (Boolean.TRUE.equals(request.requireActiveVolunteerShift())) {
            List<VolunteerShiftEntity> shifts = shiftRepository
                .findByStatusAndShiftStartLessThanEqualAndShiftEndGreaterThanEqual("ACTIVE", now, estimatedCompletion);
            if (shifts.isEmpty()) {
                reasons.add("No active volunteer shift covers the rescue window");
                return new FeasibilityResult(FeasibilityStatus.AT_RISK, estimatedCompletion, safeDeadline,
                    remainingMarginMinutes, reasons,
                    "Operational feasibility only; not a medical or microbiological safety certification.");
            }
        }

        if (remainingMarginMinutes < buffer + properties.getFeasibility().getAtRiskMarginMinutes()) {
            reasons.add("Tight margin before safety deadline (" + remainingMarginMinutes + " min remaining)");
            return new FeasibilityResult(FeasibilityStatus.AT_RISK, estimatedCompletion, safeDeadline,
                remainingMarginMinutes, reasons,
                "Operational feasibility only; not a medical or microbiological safety certification.");
        }

        reasons.add("Estimated completion fits within safe deadline and recipient receiving window");
        return new FeasibilityResult(FeasibilityStatus.FEASIBLE, estimatedCompletion, safeDeadline,
            remainingMarginMinutes, reasons,
            "Operational feasibility only; not a medical or microbiological safety certification.");
    }

    public record FeasibilityRequest(
        Long listingId,
        Long recipientOrgId,
        Instant safeDeadline,
        Instant referenceTime,
        Integer travelToDonorMinutes,
        Integer pickupHandlingMinutes,
        Integer deliveryTravelMinutes,
        Integer receivingHandlingMinutes,
        Integer planningBufferMinutes,
        Boolean requireActiveVolunteerShift
    ) {}

    public record FeasibilityResult(
        FeasibilityStatus status,
        Instant estimatedCompletionTime,
        Instant safeDeadline,
        Long remainingMarginMinutes,
        List<String> reasons,
        String disclaimer
    ) {}
}

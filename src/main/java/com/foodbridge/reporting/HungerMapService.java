package com.foodbridge.reporting;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.foodbridge.auth.UserRole;
import com.foodbridge.common.config.UserPrincipal;
import com.foodbridge.common.exception.ApiException;
import com.foodbridge.common.location.AndhraPradeshDistricts;
import com.foodbridge.common.location.AndhraPradeshDistricts.District;
import com.foodbridge.listing.DistrictFoodSupply;
import com.foodbridge.listing.FoodListingRepository;
import com.foodbridge.listing.FoodUnit;
import com.foodbridge.listing.ListingStatus;
import com.foodbridge.notification.AuditService;
import com.foodbridge.organization.OrganizationRepository;
import com.foodbridge.organization.OrganizationType;

@Service
public class HungerMapService {
    private static final ZoneId ANDHRA_PRADESH_ZONE = ZoneId.of("Asia/Kolkata");
    private static final List<District> DISTRICTS = AndhraPradeshDistricts.all();

    private final DailyFoodNeedReportRepository needReportRepository;
    private final FoodListingRepository foodListingRepository;
    private final OrganizationRepository organizationRepository;
    private final AuditService auditService;
    private final Clock clock;

    public HungerMapService(
        DailyFoodNeedReportRepository needReportRepository,
        FoodListingRepository foodListingRepository,
        OrganizationRepository organizationRepository,
        AuditService auditService,
        Clock clock
    ) {
        this.needReportRepository = needReportRepository;
        this.foodListingRepository = foodListingRepository;
        this.organizationRepository = organizationRepository;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<DistrictHungerData> getDistrictSummary() {
        LocalDate reportDate = LocalDate.now(clock.withZone(ANDHRA_PRADESH_ZONE));
        Instant now = clock.instant();

        Map<String, Long> requiredMealsByDistrict = new HashMap<>();
        Map<String, Integer> reportsByDistrict = new HashMap<>();
        for (DailyFoodNeedReport report : needReportRepository.findByReportDate(reportDate)) {
            requiredMealsByDistrict.merge(report.getDistrict(), (long) report.getRequiredMeals(), Long::sum);
            reportsByDistrict.merge(report.getDistrict(), 1, Integer::sum);
        }

        Map<String, Long> activeListingsByDistrict = new HashMap<>();
        Map<String, BigDecimal> availablePortionsByDistrict = new HashMap<>();
        for (DistrictFoodSupply supply : foodListingRepository.summarizeAvailableByDistrict(
            ListingStatus.AVAILABLE, now, FoodUnit.PORTION
        )) {
            activeListingsByDistrict.put(supply.getPickupDistrict(), supply.getActiveListings());
            availablePortionsByDistrict.put(supply.getPickupDistrict(), supply.getAvailablePortions());
        }

        List<DistrictHungerData> result = new ArrayList<>(DISTRICTS.size());
        for (District district : DISTRICTS) {
            long requiredMeals = requiredMealsByDistrict.getOrDefault(district.name(), 0L);
            long availableMeals = availablePortionsByDistrict
                .getOrDefault(district.name(), BigDecimal.ZERO)
                .setScale(0, RoundingMode.FLOOR)
                .longValue();
            long unmetMeals = Math.max(0, requiredMeals - availableMeals);
            result.add(new DistrictHungerData(
                district.name(),
                district.latitude(),
                district.longitude(),
                requiredMeals,
                availableMeals,
                unmetMeals,
                activeListingsByDistrict.getOrDefault(district.name(), 0L),
                reportsByDistrict.getOrDefault(district.name(), 0),
                statusFor(requiredMeals, availableMeals)
            ));
        }
        return result;
    }

    @Transactional
    public DailyRequirementResponse submitDailyRequirement(
        DailyRequirementRequest request,
        UserPrincipal principal
    ) {
        if (principal.role() != UserRole.RECIPIENT) {
            throw ApiException.forbidden("Only recipient organizations can report daily food requirements");
        }
        if (principal.organizationId() == null) {
            throw ApiException.forbidden("Your account must be associated with a recipient organization");
        }
        if (!AndhraPradeshDistricts.contains(request.district())) {
            throw ApiException.badRequest("INVALID_DISTRICT", "Select a valid Andhra Pradesh district");
        }
        var organization = organizationRepository.findById(principal.organizationId())
            .orElseThrow(() -> ApiException.notFound("Organization not found"));
        if (organization.getType() != OrganizationType.RECIPIENT_ORG) {
            throw ApiException.forbidden("Daily food requirements can only be reported for recipient organizations");
        }

        LocalDate reportDate = LocalDate.now(clock.withZone(ANDHRA_PRADESH_ZONE));
        Instant now = clock.instant();
        DailyFoodNeedReport report = needReportRepository
            .findByOrganizationIdAndReportDate(organization.getId(), reportDate)
            .orElseGet(() -> new DailyFoodNeedReport(
                organization.getId(),
                principal.userId(),
                request.district(),
                request.requiredMeals(),
                reportDate,
                now
            ));
        report.update(request.district(), request.requiredMeals(), principal.userId(), now);
        report = needReportRepository.save(report);

        auditService.record(
            "DAILY_FOOD_NEED",
            report.getId(),
            principal.userId(),
            "REPORT_DAILY_NEED",
            null,
            Integer.toString(report.getRequiredMeals()),
            report.getDistrict() + " · " + reportDate
        );
        return DailyRequirementResponse.from(report);
    }

    private static String statusFor(long requiredMeals, long availableMeals) {
        if (requiredMeals == 0) {
            return "NO_DATA";
        }
        long unmetMeals = requiredMeals - availableMeals;
        if (unmetMeals <= 0) {
            return "GREEN";
        }
        return availableMeals * 2 < requiredMeals ? "RED" : "YELLOW";
    }

    public record DistrictHungerData(
        String district,
        double latitude,
        double longitude,
        long dailyMealRequirement,
        long availableMealPortions,
        long unmetMeals,
        long activeSurplusListings,
        int recipientReports,
        String hungerStatus
    ) {}

    public record DailyRequirementRequest(
        @NotBlank @Size(max = 80) String district,
        @NotNull @Min(1) @Max(100000) Integer requiredMeals
    ) {}

    public record DailyRequirementResponse(
        Long id,
        String district,
        int requiredMeals,
        LocalDate reportDate,
        Instant createdAt,
        Instant updatedAt
    ) {
        public static DailyRequirementResponse from(DailyFoodNeedReport report) {
            return new DailyRequirementResponse(
                report.getId(),
                report.getDistrict(),
                report.getRequiredMeals(),
                report.getReportDate(),
                report.getCreatedAt(),
                report.getUpdatedAt()
            );
        }
    }
}

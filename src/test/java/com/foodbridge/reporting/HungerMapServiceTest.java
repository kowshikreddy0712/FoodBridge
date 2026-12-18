package com.foodbridge.reporting;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.foodbridge.auth.UserRole;
import com.foodbridge.common.config.UserPrincipal;
import com.foodbridge.common.exception.ApiException;
import com.foodbridge.listing.DistrictFoodSupply;
import com.foodbridge.listing.FoodListingRepository;
import com.foodbridge.listing.FoodUnit;
import com.foodbridge.listing.ListingStatus;
import com.foodbridge.notification.AuditService;
import com.foodbridge.organization.Organization;
import com.foodbridge.organization.OrganizationRepository;
import com.foodbridge.organization.OrganizationType;

class HungerMapServiceTest {
    private static final Instant NOW = Instant.parse("2025-04-03T08:30:00Z");
    private static final LocalDate TODAY = LocalDate.of(2025, 4, 3);

    @Test
    void aggregatesDailyNeedsAndPortionsIntoRedAndGreenDistricts() {
        var needReports = mock(DailyFoodNeedReportRepository.class);
        var foodListings = mock(FoodListingRepository.class);
        var organizationRepository = mock(OrganizationRepository.class);
        var auditService = mock(AuditService.class);
        var gunturSupply = supply("Guntur", 3L, "20");
        var ntrSupply = supply("NTR", 1L, "25");
        when(needReports.findByReportDate(TODAY)).thenReturn(List.of(
            new DailyFoodNeedReport(11L, 21L, "Guntur", 50, TODAY, NOW),
            new DailyFoodNeedReport(12L, 22L, "NTR", 20, TODAY, NOW)
        ));
        when(foodListings.summarizeAvailableByDistrict(ListingStatus.AVAILABLE, NOW, FoodUnit.PORTION))
            .thenReturn(List.of(gunturSupply, ntrSupply));

        var service = new HungerMapService(
            needReports,
            foodListings,
            organizationRepository,
            auditService,
            Clock.fixed(NOW, ZoneOffset.UTC)
        );

        var result = service.getDistrictSummary();

        var guntur = result.stream().filter(district -> district.district().equals("Guntur")).findFirst().orElseThrow();
        assertThat(guntur.dailyMealRequirement()).isEqualTo(50);
        assertThat(guntur.availableMealPortions()).isEqualTo(20);
        assertThat(guntur.unmetMeals()).isEqualTo(30);
        assertThat(guntur.hungerStatus()).isEqualTo("RED");
        assertThat(guntur.activeSurplusListings()).isEqualTo(3);

        var ntr = result.stream().filter(district -> district.district().equals("NTR")).findFirst().orElseThrow();
        assertThat(ntr.unmetMeals()).isZero();
        assertThat(ntr.hungerStatus()).isEqualTo("GREEN");
    }

    @Test
    void recipientSubmissionCreatesTodaysDistrictRequirement() {
        var needReports = mock(DailyFoodNeedReportRepository.class);
        var foodListings = mock(FoodListingRepository.class);
        var organizationRepository = mock(OrganizationRepository.class);
        var auditService = mock(AuditService.class);
        var organization = mock(Organization.class);
        when(organizationRepository.findById(45L)).thenReturn(Optional.of(organization));
        when(organization.getId()).thenReturn(45L);
        when(organization.getType()).thenReturn(OrganizationType.RECIPIENT_ORG);
        when(needReports.findByOrganizationIdAndReportDate(45L, TODAY)).thenReturn(Optional.empty());
        when(needReports.save(org.mockito.ArgumentMatchers.any(DailyFoodNeedReport.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));
        var service = new HungerMapService(
            needReports,
            foodListings,
            organizationRepository,
            auditService,
            Clock.fixed(NOW, ZoneOffset.UTC)
        );

        var response = service.submitDailyRequirement(
            new HungerMapService.DailyRequirementRequest("Guntur", 120),
            new UserPrincipal(9L, "recipient@example.test", UserRole.RECIPIENT, 45L)
        );

        assertThat(response.district()).isEqualTo("Guntur");
        assertThat(response.requiredMeals()).isEqualTo(120);
        assertThat(response.reportDate()).isEqualTo(TODAY);
    }

    @Test
    void donorCannotSubmitRecipientDailyRequirement() {
        var service = new HungerMapService(
            mock(DailyFoodNeedReportRepository.class),
            mock(FoodListingRepository.class),
            mock(OrganizationRepository.class),
            mock(AuditService.class),
            Clock.fixed(NOW, ZoneOffset.UTC)
        );

        assertThatThrownBy(() -> service.submitDailyRequirement(
            new HungerMapService.DailyRequirementRequest("Guntur", 120),
            new UserPrincipal(9L, "donor@example.test", UserRole.DONOR, 45L)
        )).isInstanceOf(ApiException.class);
    }

    private static DistrictFoodSupply supply(String district, long listings, String portions) {
        var supply = mock(DistrictFoodSupply.class);
        when(supply.getPickupDistrict()).thenReturn(district);
        when(supply.getActiveListings()).thenReturn(listings);
        when(supply.getAvailablePortions()).thenReturn(new BigDecimal(portions));
        return supply;
    }
}

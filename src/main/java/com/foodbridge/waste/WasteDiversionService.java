package com.foodbridge.waste;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.common.api.ApiException;
import com.foodbridge.common.audit.DomainEventWriter;
import com.foodbridge.listing.FoodListingEntity;
import com.foodbridge.listing.FoodListingRepository;
import com.foodbridge.organization.OrganizationEntity;
import com.foodbridge.organization.OrganizationPolicy;
import com.foodbridge.organization.OrganizationType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WasteDiversionService {
    private final WasteRecoveryFacilityRepository facilityRepository;
    private final WasteDiversionRecordRepository diversionRepository;
    private final FoodListingRepository listingRepository;
    private final OrganizationPolicy organizationPolicy;
    private final DomainEventWriter domainEventWriter;

    @Transactional(readOnly = true)
    public List<FacilityDto> listFacilities(String area, String facilityType, String wasteCategory) {
        String areaFilter = area != null ? area.trim().toLowerCase(Locale.ROOT) : "";
        String typeFilter = facilityType != null ? facilityType.trim().toUpperCase(Locale.ROOT) : "";
        String catFilter = wasteCategory != null ? wasteCategory.trim().toUpperCase(Locale.ROOT) : "";

        return facilityRepository.findAllByOrderByNameAsc().stream()
            .filter(f -> areaFilter.isEmpty() || f.getArea().toLowerCase(Locale.ROOT).contains(areaFilter))
            .filter(f -> typeFilter.isEmpty() || f.getFacilityType().equalsIgnoreCase(typeFilter))
            .filter(f -> catFilter.isEmpty() || parseCategories(f.getAcceptedWasteCategories()).contains(catFilter))
            .map(this::toFacilityDto)
            .toList();
    }

    @Transactional
    public DiversionRecordDto recordDiversion(AuthenticatedUser user, CreateDiversionRequest req) {
        OrganizationEntity donorOrg = organizationPolicy.requireApprovedOrganization(
            user.userId(), OrganizationType.DONOR_ORG);

        WasteRecoveryFacilityEntity facility = facilityRepository.findById(req.facilityId())
            .orElseThrow(() -> ApiException.notFound("Waste recovery facility not found"));

        String normalizedCategory = req.wasteCategory().trim().toUpperCase(Locale.ROOT);
        List<String> accepted = parseCategories(facility.getAcceptedWasteCategories());
        if (!accepted.contains(normalizedCategory)) {
            throw ApiException.unprocessable("UNSUPPORTED_WASTE_CATEGORY",
                "Facility '" + facility.getName() + "' does not accept waste category " + normalizedCategory
                    + ". Accepted categories: " + String.join(", ", accepted));
        }

        if (req.listingId() != null) {
            FoodListingEntity listing = listingRepository.findById(req.listingId())
                .orElseThrow(() -> ApiException.notFound("Listing not found"));
            if (!Objects.equals(listing.getDonorOrgId(), donorOrg.getId())) {
                throw ApiException.notFound("Listing not found");
            }
        }

        WasteDiversionRecordEntity record = new WasteDiversionRecordEntity();
        record.setFacilityId(facility.getId());
        record.setDonorOrgId(donorOrg.getId());
        record.setListingId(req.listingId());
        record.setWasteCategory(normalizedCategory);
        record.setQuantity(req.quantity());
        record.setUnit(req.unit().trim().toUpperCase(Locale.ROOT));
        record.setDiversionReason(req.diversionReason().trim());
        record.setRecordedByUserId(user.userId());
        record.setDivertedAt(Instant.now());

        WasteDiversionRecordEntity saved = diversionRepository.save(record);

        domainEventWriter.record(
            "WASTE_DIVERSION",
            String.valueOf(saved.getId()),
            user.userId(),
            user.role().name(),
            "WASTE_DIVERSION_RECORDED",
            Map.of(
                "facilityId", facility.getId(),
                "facilityType", facility.getFacilityType(),
                "wasteCategory", saved.getWasteCategory(),
                "quantity", saved.getQuantity(),
                "unit", saved.getUnit()
            )
        );

        return toDiversionDto(saved, facility);
    }

    @Transactional(readOnly = true)
    public List<DiversionRecordDto> listMyDiversions(AuthenticatedUser user) {
        OrganizationEntity donorOrg = organizationPolicy.requireApprovedOrganization(
            user.userId(), OrganizationType.DONOR_ORG);
        Map<Long, WasteRecoveryFacilityEntity> facilities = facilityRepository.findAll().stream()
            .collect(java.util.stream.Collectors.toMap(WasteRecoveryFacilityEntity::getId, f -> f));

        return diversionRepository.findByDonorOrgIdOrderByDivertedAtDesc(donorOrg.getId()).stream()
            .map(r -> toDiversionDto(r, facilities.get(r.getFacilityId())))
            .toList();
    }

    private List<String> parseCategories(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        return Arrays.stream(raw.split(","))
            .map(s -> s.trim().toUpperCase(Locale.ROOT))
            .filter(s -> !s.isEmpty())
            .toList();
    }

    private FacilityDto toFacilityDto(WasteRecoveryFacilityEntity f) {
        return new FacilityDto(
            f.getId(),
            f.getName(),
            f.getFacilityType(),
            f.getArea(),
            f.getAddress(),
            parseCategories(f.getAcceptedWasteCategories()),
            f.getMaxDailyCapacityKg(),
            f.getContactInfo(),
            f.isSimulated()
        );
    }

    private DiversionRecordDto toDiversionDto(WasteDiversionRecordEntity r, WasteRecoveryFacilityEntity f) {
        return new DiversionRecordDto(
            r.getId(),
            r.getFacilityId(),
            f != null ? f.getName() : "Facility #" + r.getFacilityId(),
            f != null ? f.getFacilityType() : "UNKNOWN",
            r.getListingId(),
            r.getWasteCategory(),
            r.getQuantity(),
            r.getUnit(),
            r.getDiversionReason(),
            r.getDivertedAt()
        );
    }

    public record FacilityDto(
        Long id,
        String name,
        String facilityType,
        String area,
        String address,
        List<String> acceptedWasteCategories,
        BigDecimal maxDailyCapacityKg,
        String contactInfo,
        boolean simulated
    ) {}

    public record CreateDiversionRequest(
        @NotNull Long facilityId,
        Long listingId,
        @NotBlank String wasteCategory,
        @NotNull @DecimalMin("0.001") BigDecimal quantity,
        @NotBlank String unit,
        @NotBlank String diversionReason
    ) {}

    public record DiversionRecordDto(
        Long id,
        Long facilityId,
        String facilityName,
        String facilityType,
        Long listingId,
        String wasteCategory,
        BigDecimal quantity,
        String unit,
        String diversionReason,
        Instant divertedAt
    ) {}
}

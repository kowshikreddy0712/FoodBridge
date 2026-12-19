package com.foodbridge.visit;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.common.api.ApiException;
import com.foodbridge.common.audit.DomainEventWriter;
import com.foodbridge.common.config.FoodBridgeProperties;
import com.foodbridge.listing.AllergenStatus;
import com.foodbridge.listing.FoodListingEntity;
import com.foodbridge.listing.FoodListingRepository;
import com.foodbridge.listing.ListingStatus;
import com.foodbridge.listing.ListingUnit;
import com.foodbridge.organization.OrganizationEntity;
import com.foodbridge.organization.OrganizationRepository;
import com.foodbridge.organization.OrganizationType;
import com.foodbridge.organization.VerificationStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sourcing")
@RequiredArgsConstructor
public class SourcingController {
    private static final Set<String> VALID_OUTCOMES = Set.of(
        "SURPLUS_COLLECTED", "NO_SURPLUS", "FOLLOW_UP", "DECLINED");

    private final BusinessProspectRepository prospectRepository;
    private final SourcingVisitRepository visitRepository;
    private final FoodListingRepository listingRepository;
    private final OrganizationRepository organizationRepository;
    private final DomainEventWriter domainEventWriter;
    private final FoodBridgeProperties properties;
    private final Clock clock;

    @GetMapping("/prospects")
    @PreAuthorize("hasRole('VOLUNTEER')")
    @Transactional(readOnly = true)
    public ResponseEntity<List<BusinessProspectEntity>> listProspects() {
        return ResponseEntity.ok(prospectRepository.findAllByOrderByCreatedAtDesc());
    }

    @PostMapping("/prospects")
    @PreAuthorize("hasRole('VOLUNTEER')")
    @Transactional
    public ResponseEntity<BusinessProspectEntity> createProspect(
        @AuthenticationPrincipal AuthenticatedUser user,
        @Valid @RequestBody CreateProspectRequest req) {
        Instant now = clock.instant();
        BusinessProspectEntity p = new BusinessProspectEntity();
        p.setName(req.name().trim());
        p.setBusinessType(req.businessType().trim());
        p.setAreaId(req.areaId());
        p.setAreaName(req.areaName() != null ? req.areaName().trim() : null);
        p.setAddress(req.address() != null ? req.address().trim() : null);
        p.setLatitude(req.latitude());
        p.setLongitude(req.longitude());
        p.setStatus("PROSPECT");
        p.setDiscoveredByUserId(user.userId());
        p.setCreatedAt(now);
        p.setUpdatedAt(now);
        return ResponseEntity.status(HttpStatus.CREATED).body(prospectRepository.save(p));
    }

    @GetMapping("/visits")
    @PreAuthorize("hasRole('VOLUNTEER')")
    @Transactional(readOnly = true)
    public ResponseEntity<List<SourcingVisitEntity>> listMyVisits(
        @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(visitRepository.findByVolunteerUserIdOrderByVisitedAtDesc(user.userId()));
    }

    @PostMapping("/visits")
    @PreAuthorize("hasRole('VOLUNTEER')")
    @Transactional
    public ResponseEntity<SourcingVisitEntity> recordVisit(
        @AuthenticationPrincipal AuthenticatedUser user,
        @Valid @RequestBody RecordVisitRequest req) {
        if (!VALID_OUTCOMES.contains(req.outcome())) {
            throw ApiException.badRequest("INVALID_OUTCOME", "Invalid visit outcome");
        }
        if (req.prospectId() == null && req.donorOrgId() == null) {
            throw ApiException.badRequest("TARGET_REQUIRED", "Either prospectId or donorOrgId is required");
        }
        Instant now = clock.instant();
        SourcingVisitEntity visit = new SourcingVisitEntity();
        visit.setVolunteerUserId(user.userId());
        visit.setProspectId(req.prospectId());
        visit.setDonorOrgId(req.donorOrgId());
        visit.setVisitedAt(now);
        visit.setOutcome(req.outcome());
        visit.setFeedback(req.feedback().trim());
        visit.setCollectedQty(req.collectedQty());
        visit.setCollectedUnit(req.collectedUnit() != null ? req.collectedUnit().name() : null);
        visit.setCreatedAt(now);
        visit = visitRepository.save(visit);

        if ("SURPLUS_COLLECTED".equals(req.outcome()) && Boolean.TRUE.equals(req.publishStockListing())) {
            if (req.collectedQty() == null || req.collectedUnit() == null || req.expiryAt() == null
                || !req.expiryAt().isAfter(now) || req.storageNotes() == null || req.storageNotes().isBlank()) {
                throw ApiException.badRequest("MISSING_STOCK_SAFETY_FIELDS",
                    "Collected quantity, unit, future expiryAt, and storageNotes are required to publish volunteer stock");
            }
            Long donorOrgId = req.donorOrgId();
            if (donorOrgId == null) {
                donorOrgId = organizationRepository.findByTypeAndVerificationStatus(
                        OrganizationType.DONOR_ORG, VerificationStatus.APPROVED)
                    .stream().findFirst().map(OrganizationEntity::getId)
                    .orElseThrow(() -> ApiException.unprocessable("NO_SPONSOR_ORG",
                        "No approved donor organization available to anchor volunteer stock listing"));
            }
            FoodListingEntity stock = new FoodListingEntity();
            stock.setDonorOrgId(donorOrgId);
            stock.setCreatedByUserId(user.userId());
            stock.setTitle(req.stockTitle() != null && !req.stockTitle().isBlank()
                ? req.stockTitle().trim() : "Volunteer Sourced Surplus");
            stock.setCategory(req.foodCategory() != null && !req.foodCategory().isBlank()
                ? req.foodCategory().trim() : "Prepared Meals");
            stock.setQuantity(req.collectedQty());
            stock.setReservedQty(BigDecimal.ZERO);
            stock.setUnit(req.collectedUnit());
            stock.setPreparedAt(now);
            stock.setExpiryAt(req.expiryAt());
            stock.setStorageNotes(req.storageNotes().trim());
            stock.setAllergenStatus(AllergenStatus.UNKNOWN);
            stock.setStatus(ListingStatus.AVAILABLE);
            stock.setSourceType("VOLUNTEER_STOCK");
            stock.setSourcingVisitId(visit.getId());
            stock.setPickupArea(req.pickupArea() != null ? req.pickupArea().trim() : "Downtown");
            stock.setPickupAddress(req.pickupAddress() != null ? req.pickupAddress().trim() : "Volunteer Mobile Stock");
            stock.setAttestedByUserId(user.userId());
            stock.setAttestedAt(now);
            stock.setAttestationVersion(properties.getWorkflow().getAttestationVersion());
            stock.setPublishedAt(now);
            stock.setCreatedAt(now);
            stock.setUpdatedAt(now);
            stock = listingRepository.save(stock);

            visit.setStockListingId(stock.getId());
            visit = visitRepository.save(visit);
        }

        domainEventWriter.record("SOURCING_VISIT", String.valueOf(visit.getId()), user.userId(),
            null, visit.getOutcome(), Map.of("stockListingId", visit.getStockListingId() == null ? 0 : visit.getStockListingId()));

        return ResponseEntity.status(HttpStatus.CREATED).body(visit);
    }

    @GetMapping("/stock")
    @PreAuthorize("hasRole('VOLUNTEER')")
    @Transactional(readOnly = true)
    public ResponseEntity<List<FoodListingEntity>> listMyStock(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(listingRepository.findAll().stream()
            .filter(l -> "VOLUNTEER_STOCK".equals(l.getSourceType()) && l.getCreatedByUserId().equals(user.userId()))
            .toList());
    }

    public record CreateProspectRequest(
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Size(max = 40) String businessType,
        Long areaId,
        @Size(max = 100) String areaName,
        @Size(max = 255) String address,
        BigDecimal latitude,
        BigDecimal longitude
    ) {}

    public record RecordVisitRequest(
        Long prospectId,
        Long donorOrgId,
        @NotBlank String outcome,
        @NotBlank @Size(max = 2000) String feedback,
        @DecimalMin("0.001") BigDecimal collectedQty,
        ListingUnit collectedUnit,
        Boolean publishStockListing,
        String stockTitle,
        String foodCategory,
        Instant expiryAt,
        String storageNotes,
        String pickupArea,
        String pickupAddress
    ) {}
}

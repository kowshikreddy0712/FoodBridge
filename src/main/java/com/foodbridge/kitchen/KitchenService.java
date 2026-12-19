package com.foodbridge.kitchen;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.auth.UserRole;
import com.foodbridge.availability.AvailabilityService;
import com.foodbridge.common.api.ApiException;
import com.foodbridge.common.audit.DomainEventWriter;
import com.foodbridge.listing.FoodListingEntity;
import com.foodbridge.listing.FoodListingRepository;
import com.foodbridge.notification.OutboxWriter;
import com.foodbridge.organization.OrganizationEntity;
import com.foodbridge.organization.OrganizationMemberRepository;
import com.foodbridge.organization.OrganizationPolicy;
import com.foodbridge.organization.OrganizationRepository;
import com.foodbridge.organization.OrganizationType;
import com.foodbridge.organization.VerificationStatus;
import com.foodbridge.reservation.ReservationEntity;
import com.foodbridge.reservation.ReservationRepository;
import com.foodbridge.reservation.ReservationStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class KitchenService {
    private static final Set<String> VALID_INSPECTION_OUTCOMES = Set.of(
        "IMMEDIATE_DISTRIBUTION", "APPROVED_TEMP_STORAGE", "REJECTED");

    private final KitchenCapabilityRepository capabilityRepository;
    private final KitchenPartnershipRepository partnershipRepository;
    private final FoodBatchRepository batchRepository;
    private final FoodInspectionRepository inspectionRepository;
    private final TemperatureRecordRepository temperatureRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final OrganizationPolicy organizationPolicy;
    private final AvailabilityService availabilityService;
    private final FoodListingRepository listingRepository;
    private final ReservationRepository reservationRepository;
    private final DomainEventWriter domainEventWriter;
    private final OutboxWriter outboxWriter;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<AvailableKitchenDto> listAvailableKitchens(Instant atParam, String foodCategory, BigDecimal requiredQty) {
        Instant at = atParam != null ? atParam : clock.instant();
        List<OrganizationEntity> kitchens = organizationRepository
            .findByTypeAndVerificationStatus(OrganizationType.RECIPIENT_ORG, VerificationStatus.APPROVED)
            .stream()
            .filter(o -> "COMMUNITY_KITCHEN".equalsIgnoreCase(o.getCategory()))
            .toList();

        if (kitchens.isEmpty()) {
            return List.of();
        }
        List<Long> kitchenIds = kitchens.stream()
            .map(OrganizationEntity::getId)
            .toList();
        Map<Long, KitchenCapabilityEntity> capabilitiesByOrg = capabilityRepository.findAllById(kitchenIds).stream()
            .collect(Collectors.toMap(KitchenCapabilityEntity::getOrgId, Function.identity()));
        Map<Long, AvailabilityService.WindowCheckResult> availabilityByOrg =
            availabilityService.evaluateOrganizationAvailabilityBatch(kitchenIds, at);

        List<AvailableKitchenDto> result = new ArrayList<>();
        for (OrganizationEntity org : kitchens) {
            KitchenCapabilityEntity cap = capabilitiesByOrg.get(org.getId());
            if (cap == null || !cap.isStaffAvailable()) {
                continue;
            }
            if (requiredQty != null && cap.getAvailableCapacity().compareTo(requiredQty) < 0) {
                continue;
            }
            if (foodCategory != null && !foodCategory.isBlank() && cap.getAcceptedCategories() != null
                && !cap.getAcceptedCategories().toLowerCase().contains(foodCategory.trim().toLowerCase())) {
                continue;
            }
            AvailabilityService.WindowCheckResult win = availabilityByOrg.get(org.getId());
            if (win == null || !win.open()) {
                continue;
            }
            result.add(new AvailableKitchenDto(
                org.getId(),
                org.getName(),
                org.getServiceArea(),
                cap.getMaxCapacity(),
                cap.getAvailableCapacity(),
                cap.getCapacityUnit(),
                cap.isRefrigeratedStorage(),
                cap.isHotHolding(),
                cap.isAmbientStorage(),
                cap.getAcceptedCategories(),
                win.reason(),
                cap.isSimulatedDemo()
            ));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public KitchenDashboardDto getMyDashboard(AuthenticatedUser user) {
        OrganizationEntity kitchen = requireApprovedKitchen(user);
        KitchenCapabilityEntity cap = capabilityRepository.findById(kitchen.getId()).orElse(null);
        List<FoodBatchEntity> batches = batchRepository.findByKitchenOrgIdOrderByCreatedAtDesc(kitchen.getId());
        List<KitchenPartnershipEntity> partnerships = partnershipRepository
            .findByKitchenOrgIdAndStatus(kitchen.getId(), "ACTIVE");
        Map<Long, String> partnerNames = loadOrganizationNames(partnerships.stream()
            .map(KitchenPartnershipEntity::getPartnerNgoOrgId)
            .collect(Collectors.toSet()));
        List<ReservationEntity> incoming = reservationRepository.findByRecipientOrgIdOrderByCreatedAtDesc(kitchen.getId())
            .stream()
            .filter(r -> r.getStatus() == ReservationStatus.RESERVED
                || r.getStatus() == ReservationStatus.PICKUP_CONFIRMED
                || r.getStatus() == ReservationStatus.COLLECTED)
            .toList();

        return new KitchenDashboardDto(
            kitchen.getId(),
            kitchen.getName(),
            kitchen.getCategory(),
            cap,
            batches,
            partnerships.stream().map(p -> buildPartnerDto(p, partnerNames)).toList(),
            incoming,
            "Kitchen receipt is an intermediate rescue transfer; only final verified distributions count toward redistributed impact."
        );
    }

    @Transactional
    public KitchenCapabilityEntity updateCapabilities(AuthenticatedUser user, UpdateCapabilitiesRequest req) {
        if (user.role() != UserRole.RECIPIENT) {
            throw ApiException.forbidden("RECIPIENT_REQUIRED", "Only recipient organizations can manage kitchen capabilities");
        }
        OrganizationEntity org = organizationPolicy.requireApprovedOrganization(
            user.userId(), OrganizationType.RECIPIENT_ORG);
        if (Boolean.TRUE.equals(req.registerAsCommunityKitchen())) {
            org.setCategory("COMMUNITY_KITCHEN");
            org.setUpdatedAt(clock.instant());
            organizationRepository.save(org);
        } else if (!"COMMUNITY_KITCHEN".equalsIgnoreCase(org.getCategory())) {
            throw ApiException.forbidden("KITCHEN_CATEGORY_REQUIRED",
                "Organization must be a COMMUNITY_KITCHEN to update kitchen capabilities");
        }

        Instant now = clock.instant();
        KitchenCapabilityEntity cap = capabilityRepository.findById(org.getId())
            .orElseGet(() -> {
                KitchenCapabilityEntity c = new KitchenCapabilityEntity();
                c.setOrgId(org.getId());
                c.setCreatedAt(now);
                return c;
            });
        cap.setMaxCapacity(req.maxCapacity());
        cap.setAvailableCapacity(req.availableCapacity().min(req.maxCapacity()));
        cap.setCapacityUnit(req.capacityUnit().toUpperCase());
        cap.setRefrigeratedStorage(req.refrigeratedStorage());
        cap.setHotHolding(req.hotHolding());
        cap.setAmbientStorage(req.ambientStorage());
        cap.setStaffAvailable(req.staffAvailable());
        cap.setAcceptedCategories(req.acceptedCategories());
        cap.setUpdatedAt(now);
        return capabilityRepository.save(cap);
    }

    @Transactional
    public FoodBatchEntity recordReceipt(AuthenticatedUser user, RecordReceiptRequest req) {
        OrganizationEntity kitchen = requireApprovedKitchen(user);
        KitchenCapabilityEntity cap = capabilityRepository.findById(kitchen.getId())
            .orElseThrow(() -> ApiException.unprocessable("CAPABILITIES_NOT_CONFIGURED",
                "Configure kitchen capabilities before receiving batches"));
        if (cap.getAvailableCapacity().compareTo(req.quantity()) < 0) {
            throw ApiException.conflict("INSUFFICIENT_KITCHEN_CAPACITY",
                "Batch quantity exceeds available kitchen capacity (" + cap.getAvailableCapacity() + ")");
        }

        Instant now = clock.instant();
        Instant preparedAt = req.preparedAt();
        Instant safeDeadline = req.safeConsumptionDeadline();
        if (req.sourceListingId() != null) {
            FoodListingEntity listing = listingRepository.findById(req.sourceListingId()).orElse(null);
            if (listing != null) {
                if (listing.getPreparedAt() != null) preparedAt = listing.getPreparedAt();
                // Do not auto-extend safe deadline past original listing expiry
                if (safeDeadline == null || safeDeadline.isAfter(listing.getExpiryAt())) {
                    safeDeadline = listing.getExpiryAt();
                }
            }
        }
        if (safeDeadline == null || !safeDeadline.isAfter(now)) {
            throw ApiException.unprocessable("BATCH_EXPIRED",
                "Cannot receive expired food for human redistribution");
        }

        cap.setAvailableCapacity(cap.getAvailableCapacity().subtract(req.quantity()));
        cap.setUpdatedAt(now);
        capabilityRepository.save(cap);

        FoodBatchEntity batch = new FoodBatchEntity();
        batch.setBatchCode("FB-BATCH-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        batch.setSourceListingId(req.sourceListingId());
        batch.setSourceReservationId(req.sourceReservationId());
        batch.setKitchenOrgId(kitchen.getId());
        batch.setTitle(req.title().trim());
        batch.setFoodCategory(req.foodCategory().trim());
        batch.setQuantity(req.quantity());
        batch.setRemainingQty(req.quantity());
        batch.setUnit(req.unit().toUpperCase());
        batch.setPreparedAt(preparedAt != null ? preparedAt : now);
        batch.setReceivedAt(now);
        batch.setSafeConsumptionDeadline(safeDeadline);
        batch.setStorageMethod(req.storageMethod().trim());
        batch.setStatus("RECEIVED");
        batch.setIntermediateTransfer(true);
        batch.setCreatedAt(now);
        batch.setUpdatedAt(now);
        batch = batchRepository.save(batch);

        domainEventWriter.record("FOOD_BATCH", String.valueOf(batch.getId()), user.userId(),
            null, "RECEIVED", Map.of("kitchenOrgId", kitchen.getId(), "qty", batch.getQuantity()));
        return batch;
    }

    @Transactional
    public FoodInspectionEntity recordInspection(AuthenticatedUser user, RecordInspectionRequest req) {
        OrganizationEntity kitchen = requireApprovedKitchen(user);
        if (!VALID_INSPECTION_OUTCOMES.contains(req.outcome())) {
            throw ApiException.badRequest("INVALID_OUTCOME", "Invalid inspection outcome");
        }
        FoodBatchEntity batch = batchRepository.findById(req.batchId())
            .filter(b -> b.getKitchenOrgId().equals(kitchen.getId()))
            .orElseThrow(() -> ApiException.notFound("Food batch not found"));

        Instant now = clock.instant();
        if (!batch.getSafeConsumptionDeadline().isAfter(now) && !"REJECTED".equals(req.outcome())) {
            throw ApiException.unprocessable("BATCH_EXPIRED",
                "Expired batch cannot be approved for distribution or storage; mark REJECTED");
        }
        if (req.rejectedQty().compareTo(BigDecimal.ZERO) > 0
            && (req.rejectionReason() == null || req.rejectionReason().isBlank())) {
            throw ApiException.unprocessable("REJECTION_REASON_REQUIRED",
                "Rejection reason is required when rejecting any quantity");
        }

        FoodInspectionEntity insp = new FoodInspectionEntity();
        insp.setBatchId(batch.getId());
        insp.setInspectorUserId(user.userId());
        insp.setOutcome(req.outcome());
        insp.setAcceptedQty(req.acceptedQty());
        insp.setRejectedQty(req.rejectedQty());
        insp.setTemperatureC(req.temperatureC());
        insp.setRejectionReason(req.rejectionReason());
        insp.setNotes(req.notes());
        insp.setInspectedAt(now);
        insp = inspectionRepository.save(insp);

        if (req.temperatureC() != null) {
            TemperatureRecordEntity temp = new TemperatureRecordEntity();
            temp.setBatchId(batch.getId());
            temp.setRecordedByUserId(user.userId());
            temp.setTemperatureC(req.temperatureC());
            temp.setStorageMethod(batch.getStorageMethod());
            temp.setRecordedAt(now);
            temperatureRepository.save(temp);
        }

        if ("REJECTED".equals(req.outcome())) {
            batch.setStatus("REJECTED");
            batch.setRemainingQty(BigDecimal.ZERO);
        } else if ("APPROVED_TEMP_STORAGE".equals(req.outcome())) {
            batch.setStatus("STORED");
            batch.setRemainingQty(req.acceptedQty());
        } else {
            batch.setStatus("RECEIVED");
            batch.setRemainingQty(req.acceptedQty());
        }
        batch.setUpdatedAt(now);
        batchRepository.save(batch);

        if (!"REJECTED".equals(req.outcome()) && req.acceptedQty().compareTo(BigDecimal.ZERO) > 0) {
            Set<Long> partnerOrgIds = partnershipRepository
                .findByKitchenOrgIdAndStatus(kitchen.getId(), "ACTIVE").stream()
                .map(KitchenPartnershipEntity::getPartnerNgoOrgId)
                .collect(Collectors.toSet());
            List<Long> partnerUsers = partnerOrgIds.isEmpty() ? List.of()
                : memberRepository.findByIdOrgIdIn(partnerOrgIds).stream()
                    .map(m -> m.getId().getUserId())
                    .distinct()
                    .toList();
            outboxWriter.enqueue(
                "KITCHEN_BATCH_READY:" + batch.getId(),
                "KITCHEN_INVENTORY_AVAILABLE",
                partnerUsers,
                "Community kitchen inventory available",
                kitchen.getName() + " has " + req.acceptedQty() + " " + batch.getUnit()
                    + " of \"" + batch.getTitle() + "\" ready for onward NGO pickup.",
                Map.of("batchId", batch.getId(), "kitchenOrgId", kitchen.getId())
            );
        }
        return insp;
    }

    @Transactional
    public PartnerDto createPartnership(AuthenticatedUser user, Long partnerNgoOrgId) {
        OrganizationEntity kitchen = requireApprovedKitchen(user);
        OrganizationEntity partner = organizationRepository.findById(partnerNgoOrgId)
            .orElseThrow(() -> ApiException.notFound("Partner NGO organization not found"));
        if (partner.getType() != OrganizationType.RECIPIENT_ORG
            || partner.getVerificationStatus() != VerificationStatus.APPROVED) {
            throw ApiException.unprocessable("INVALID_PARTNER", "Partner must be an approved recipient organization");
        }
        if (partnershipRepository.existsByKitchenOrgIdAndPartnerNgoOrgIdAndStatus(
            kitchen.getId(), partnerNgoOrgId, "ACTIVE")) {
            throw ApiException.conflict("PARTNERSHIP_EXISTS", "Partnership already exists");
        }
        KitchenPartnershipEntity p = new KitchenPartnershipEntity();
        p.setKitchenOrgId(kitchen.getId());
        p.setPartnerNgoOrgId(partnerNgoOrgId);
        p.setStatus("ACTIVE");
        p.setCreatedAt(clock.instant());
        p = partnershipRepository.save(p);
        return toPartnerDto(p);
    }

    @Transactional
    public FoodBatchEntity transferOnward(AuthenticatedUser user, OnwardTransferRequest req) {
        OrganizationEntity kitchen = requireApprovedKitchen(user);
        FoodBatchEntity parent = batchRepository.findById(req.batchId())
            .filter(b -> b.getKitchenOrgId().equals(kitchen.getId()))
            .orElseThrow(() -> ApiException.notFound("Food batch not found"));

        Instant now = clock.instant();
        if ("REJECTED".equals(parent.getStatus()) || "EXPIRED".equals(parent.getStatus())
            || !parent.getSafeConsumptionDeadline().isAfter(now)) {
            throw ApiException.unprocessable("BATCH_NOT_ELIGIBLE",
                "Rejected or expired batches cannot be transferred onward");
        }
        if (!partnershipRepository.existsByKitchenOrgIdAndPartnerNgoOrgIdAndStatus(
            kitchen.getId(), req.partnerNgoOrgId(), "ACTIVE")) {
            throw ApiException.forbidden("PARTNERSHIP_REQUIRED",
                "Onward transfer requires an active NGO partnership with the kitchen");
        }
        if (parent.getRemainingQty().compareTo(req.quantity()) < 0) {
            throw ApiException.conflict("INSUFFICIENT_BATCH_QTY",
                "Requested transfer exceeds remaining batch quantity (" + parent.getRemainingQty() + ")");
        }

        parent.setRemainingQty(parent.getRemainingQty().subtract(req.quantity()));
        if (parent.getRemainingQty().compareTo(BigDecimal.ZERO) == 0) {
            parent.setStatus("DISTRIBUTED_ONWARD");
        }
        parent.setUpdatedAt(now);
        batchRepository.save(parent);

        FoodBatchEntity child = new FoodBatchEntity();
        child.setBatchCode("FB-BATCH-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        child.setSourceListingId(parent.getSourceListingId());
        child.setSourceReservationId(parent.getSourceReservationId());
        child.setParentBatchId(parent.getId());
        child.setKitchenOrgId(kitchen.getId());
        child.setRecipientNgoOrgId(req.partnerNgoOrgId());
        child.setTitle(parent.getTitle());
        child.setFoodCategory(parent.getFoodCategory());
        child.setQuantity(req.quantity());
        child.setRemainingQty(req.quantity());
        child.setUnit(parent.getUnit());
        child.setPreparedAt(parent.getPreparedAt());
        child.setReceivedAt(now);
        child.setSafeConsumptionDeadline(parent.getSafeConsumptionDeadline());
        child.setStorageMethod(parent.getStorageMethod());
        child.setStatus("DISTRIBUTED_ONWARD");
        child.setIntermediateTransfer(false);
        child.setCreatedAt(now);
        child.setUpdatedAt(now);
        child = batchRepository.save(child);

        domainEventWriter.record("FOOD_BATCH", String.valueOf(child.getId()), user.userId(),
            null, "DISTRIBUTED_ONWARD",
            Map.of("parentBatchId", parent.getId(), "partnerNgoOrgId", req.partnerNgoOrgId(), "qty", req.quantity()));
        return child;
    }

    private OrganizationEntity requireApprovedKitchen(AuthenticatedUser user) {
        if (user.role() != UserRole.RECIPIENT) {
            throw ApiException.forbidden("RECIPIENT_REQUIRED", "Only recipient organizations can access kitchen controls");
        }
        OrganizationEntity org = organizationPolicy.requireApprovedOrganization(
            user.userId(), OrganizationType.RECIPIENT_ORG);
        if (!"COMMUNITY_KITCHEN".equalsIgnoreCase(org.getCategory())) {
            throw ApiException.forbidden("KITCHEN_CATEGORY_REQUIRED",
                "Organization category must be COMMUNITY_KITCHEN to perform this operation");
        }
        return org;
    }

    private Map<Long, String> loadOrganizationNames(Set<Long> orgIds) {
        if (orgIds.isEmpty()) {
            return Map.of();
        }
        return organizationRepository.findAllById(orgIds).stream()
            .collect(Collectors.toMap(OrganizationEntity::getId, OrganizationEntity::getName));
    }

    private PartnerDto toPartnerDto(KitchenPartnershipEntity p) {
        String name = organizationRepository.findById(p.getPartnerNgoOrgId())
            .map(OrganizationEntity::getName).orElse("NGO #" + p.getPartnerNgoOrgId());
        return new PartnerDto(p.getId(), p.getPartnerNgoOrgId(), name, p.getStatus(), p.getCreatedAt());
    }

    private PartnerDto buildPartnerDto(KitchenPartnershipEntity p, Map<Long, String> orgNames) {
        String name = orgNames.getOrDefault(p.getPartnerNgoOrgId(), "NGO #" + p.getPartnerNgoOrgId());
        return new PartnerDto(p.getId(), p.getPartnerNgoOrgId(), name, p.getStatus(), p.getCreatedAt());
    }

    public record AvailableKitchenDto(
        Long orgId,
        String name,
        String serviceArea,
        BigDecimal maxCapacity,
        BigDecimal availableCapacity,
        String capacityUnit,
        boolean refrigeratedStorage,
        boolean hotHolding,
        boolean ambientStorage,
        String acceptedCategories,
        String availabilityNote,
        boolean simulatedDemo
    ) {}

    public record PartnerDto(Long id, Long partnerNgoOrgId, String partnerNgoName, String status, Instant createdAt) {}

    public record KitchenDashboardDto(
        Long orgId,
        String name,
        String category,
        KitchenCapabilityEntity capabilities,
        List<FoodBatchEntity> inventory,
        List<PartnerDto> partnerships,
        List<ReservationEntity> incomingReservations,
        String chainOfCustodyNote
    ) {}

    public record UpdateCapabilitiesRequest(
        Boolean registerAsCommunityKitchen,
        @NotNull @DecimalMin("0.000") BigDecimal maxCapacity,
        @NotNull @DecimalMin("0.000") BigDecimal availableCapacity,
        @NotBlank String capacityUnit,
        boolean refrigeratedStorage,
        boolean hotHolding,
        boolean ambientStorage,
        boolean staffAvailable,
        String acceptedCategories
    ) {}

    public record RecordReceiptRequest(
        Long sourceListingId,
        Long sourceReservationId,
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 80) String foodCategory,
        @NotNull @DecimalMin("0.001") BigDecimal quantity,
        @NotBlank String unit,
        Instant preparedAt,
        Instant safeConsumptionDeadline,
        @NotBlank String storageMethod
    ) {}

    public record RecordInspectionRequest(
        @NotNull Long batchId,
        @NotBlank String outcome,
        @NotNull @DecimalMin("0.000") BigDecimal acceptedQty,
        @NotNull @DecimalMin("0.000") BigDecimal rejectedQty,
        BigDecimal temperatureC,
        String rejectionReason,
        String notes
    ) {}

    public record OnwardTransferRequest(
        @NotNull Long batchId,
        @NotNull Long partnerNgoOrgId,
        @NotNull @DecimalMin("0.001") BigDecimal quantity
    ) {}
}

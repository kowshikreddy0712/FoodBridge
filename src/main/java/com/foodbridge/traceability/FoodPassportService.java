package com.foodbridge.traceability;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.foodbridge.common.api.ApiException;
import com.foodbridge.common.audit.DomainEventEntity;
import com.foodbridge.common.audit.DomainEventRepository;
import com.foodbridge.kitchen.FoodBatchEntity;
import com.foodbridge.kitchen.FoodBatchRepository;
import com.foodbridge.kitchen.FoodInspectionEntity;
import com.foodbridge.kitchen.FoodInspectionRepository;
import com.foodbridge.listing.FoodListingEntity;
import com.foodbridge.listing.FoodListingRepository;
import com.foodbridge.listing.ListingAllergenRepository;
import com.foodbridge.organization.OrganizationEntity;
import com.foodbridge.organization.OrganizationRepository;
import com.foodbridge.pickup.CustodyTransferEntity;
import com.foodbridge.pickup.CustodyTransferRepository;
import com.foodbridge.pickup.PickupEntity;
import com.foodbridge.pickup.PickupRepository;
import com.foodbridge.reservation.ReservationEntity;
import com.foodbridge.reservation.ReservationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FoodPassportService {
    public static final String DISCLAIMER =
        "This passport provides recorded traceability information. It does not independently certify food safety.";

    private final FoodListingRepository listingRepository;
    private final ListingAllergenRepository allergenRepository;
    private final OrganizationRepository organizationRepository;
    private final ReservationRepository reservationRepository;
    private final PickupRepository pickupRepository;
    private final CustodyTransferRepository custodyTransferRepository;
    private final FoodBatchRepository batchRepository;
    private final FoodInspectionRepository inspectionRepository;
    private final DomainEventRepository domainEventRepository;

    @Transactional
    public String ensureListingPassportRef(Long listingId) {
        FoodListingEntity listing = listingRepository.findById(listingId)
            .orElseThrow(() -> ApiException.notFound("Listing not found"));
        if (listing.getPassportRef() == null || listing.getPassportRef().isBlank()) {
            listing.setPassportRef(UUID.randomUUID().toString());
            listingRepository.save(listing);
        }
        return listing.getPassportRef();
    }

    @Transactional(readOnly = true)
    public FoodPassportDto getByReference(String reference) {
        FoodListingEntity listing = listingRepository.findByPassportRef(reference).orElse(null);
        FoodBatchEntity batch = listing == null
            ? batchRepository.findByPassportRef(reference).orElse(null)
            : null;

        if (listing == null && batch == null) {
            throw ApiException.notFound("Food passport not found");
        }

        if (listing != null) {
            return buildListingPassport(listing);
        }
        return buildBatchPassport(batch);
    }

    private FoodPassportDto buildListingPassport(FoodListingEntity listing) {
        OrganizationEntity donor = organizationRepository.findById(listing.getDonorOrgId()).orElse(null);
        List<String> allergens = allergenRepository.findByIdListingId(listing.getId()).stream()
            .map(a -> a.getId().getAllergen()).toList();
        List<ReservationEntity> reservations = reservationRepository.findByListingId(listing.getId());

        List<CustodyStep> custody = new ArrayList<>();
        custody.add(new CustodyStep("DONOR_PUBLISHED",
            donor != null ? donor.getName() : "Verified Donor",
            listing.getPublishedAt() != null ? listing.getPublishedAt() : listing.getCreatedAt(),
            "Listed " + listing.getQuantity() + " " + listing.getUnit() + " in " + listing.getPickupArea()));

        String collectionStatus = listing.getStatus().name();
        String verificationStatus = "UNVERIFIED";

        for (ReservationEntity r : reservations) {
            PickupEntity p = pickupRepository.findByReservationId(r.getId()).orElse(null);
            if (p != null) {
                collectionStatus = p.getStatus().name();
                if (p.getCollectedAt() != null) {
                    custody.add(new CustodyStep("COLLECTED",
                        "Assigned Pickup #" + p.getId(),
                        p.getCollectedAt(),
                        "Physical collection recorded"));
                }
                for (CustodyTransferEntity ct : custodyTransferRepository.findByPickupIdOrderByTransferredAtAsc(p.getId())) {
                    custody.add(new CustodyStep("CUSTODY_TRANSFER",
                        "Volunteer #" + ct.getToUserId(),
                        ct.getTransferredAt(),
                        ct.getReason()));
                }
            }
            if ("VERIFIED".equals(r.getStatus().name())) {
                verificationStatus = "VERIFIED";
                custody.add(new CustodyStep("VERIFIED_HANDOVER",
                    "Two-Party Confirmed",
                    r.getVerifiedAt(),
                    "Verified " + r.getVerifiedQty() + " " + listing.getUnit()));
            }
        }

        // Notice: No private street addresses, phone numbers, JWTs, or confirmation codes exposed
        return new FoodPassportDto(
            listing.getPassportRef(),
            "DON-" + listing.getId(),
            listing.getTitle(),
            listing.getCategory(),
            donor != null ? donor.getName() : "Verified Donor",
            listing.getPickupArea(),
            listing.getQuantity(),
            listing.getUnit().name(),
            listing.getPreparedAt(),
            listing.getStorageNotes(),
            listing.getAllergenStatus().name(),
            allergens,
            listing.getExpiryAt(),
            collectionStatus,
            verificationStatus,
            custody,
            List.of(),
            DISCLAIMER
        );
    }

    private FoodPassportDto buildBatchPassport(FoodBatchEntity batch) {
        OrganizationEntity kitchen = organizationRepository.findById(batch.getKitchenOrgId()).orElse(null);
        List<FoodInspectionEntity> inspections = inspectionRepository.findByBatchIdOrderByInspectedAtDesc(batch.getId());
        List<InspectionSummary> inspSummaries = inspections.stream()
            .map(i -> new InspectionSummary(i.getOutcome(), i.getAcceptedQty(), i.getRejectedQty(),
                i.getTemperatureC(), i.getInspectedAt()))
            .toList();

        List<CustodyStep> custody = new ArrayList<>();
        custody.add(new CustodyStep("KITCHEN_RECEIVED",
            kitchen != null ? kitchen.getName() : "Community Kitchen",
            batch.getReceivedAt(),
            "Batch " + batch.getBatchCode() + " received (" + batch.getStorageMethod() + ")"));

        for (DomainEventEntity ev : domainEventRepository
            .findByAggregateTypeAndAggregateIdOrderByOccurredAtAsc("FOOD_BATCH", String.valueOf(batch.getId()))) {
            custody.add(new CustodyStep(ev.getToState(), "System Audit", ev.getOccurredAt(), "Batch state transition"));
        }

        return new FoodPassportDto(
            batch.getPassportRef(),
            batch.getBatchCode(),
            batch.getTitle(),
            batch.getFoodCategory(),
            kitchen != null ? kitchen.getName() : "Community Kitchen",
            kitchen != null ? kitchen.getServiceArea() : null,
            batch.getQuantity(),
            batch.getUnit(),
            batch.getPreparedAt(),
            batch.getStorageMethod(),
            "DECLARED_ON_SOURCE",
            List.of(),
            batch.getSafeConsumptionDeadline(),
            batch.getStatus(),
            batch.isIntermediateTransfer() ? "INTERMEDIATE_TRANSFER" : "DISTRIBUTED",
            custody,
            inspSummaries,
            DISCLAIMER
        );
    }

    public record CustodyStep(String event, String actor, Instant timestamp, String detail) {}
    public record InspectionSummary(String outcome, BigDecimal acceptedQty, BigDecimal rejectedQty,
                                    BigDecimal temperatureC, Instant inspectedAt) {}

    public record FoodPassportDto(
        String reference,
        String donationRef,
        String foodName,
        String category,
        String originalSourceName,
        String approximateArea,
        BigDecimal quantity,
        String unit,
        Instant preparedAt,
        String storageRequirements,
        String allergenStatus,
        List<String> allergens,
        Instant applicableDeadline,
        String collectionStatus,
        String verificationStatus,
        List<CustodyStep> custodyHistory,
        List<InspectionSummary> inspections,
        String disclaimer
    ) {}
}

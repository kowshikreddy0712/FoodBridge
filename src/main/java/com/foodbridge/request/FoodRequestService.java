package com.foodbridge.request;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.auth.UserRole;
import com.foodbridge.common.api.ApiException;
import com.foodbridge.common.audit.DomainEventWriter;
import com.foodbridge.common.config.FoodBridgeProperties;
import com.foodbridge.listing.AllergenStatus;
import com.foodbridge.listing.FoodListingEntity;
import com.foodbridge.listing.FoodListingRepository;
import com.foodbridge.listing.ListingStatus;
import com.foodbridge.notification.OutboxWriter;
import com.foodbridge.organization.OrganizationEntity;
import com.foodbridge.organization.OrganizationMemberRepository;
import com.foodbridge.organization.OrganizationPolicy;
import com.foodbridge.organization.OrganizationRepository;
import com.foodbridge.organization.OrganizationType;
import com.foodbridge.organization.VerificationStatus;
import com.foodbridge.request.dto.CreateFoodRequestDto;
import com.foodbridge.request.dto.CreateOfferDto;
import com.foodbridge.request.dto.FoodRequestViewDto;
import com.foodbridge.reservation.ConfirmationCodeService;
import com.foodbridge.reservation.ReservationEntity;
import com.foodbridge.reservation.ReservationRepository;
import com.foodbridge.reservation.ReservationStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FoodRequestService {
    private static final List<FoodRequestStatus> ACTIVE_STATUSES = List.of(
        FoodRequestStatus.OPEN, FoodRequestStatus.PARTIALLY_FULFILLED);

    private final FoodRequestRepository requestRepository;
    private final FoodRequestOfferRepository offerRepository;
    private final FoodListingRepository listingRepository;
    private final ReservationRepository reservationRepository;
    private final OrganizationPolicy organizationPolicy;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final ConfirmationCodeService confirmationCodeService;
    private final DomainEventWriter domainEventWriter;
    private final OutboxWriter outboxWriter;
    private final FoodBridgeProperties properties;
    private final Clock clock;

    @Transactional
    public FoodRequestViewDto create(AuthenticatedUser user, CreateFoodRequestDto dto) {
        if (user.role() != UserRole.RECIPIENT) {
            throw ApiException.forbidden("RECIPIENT_REQUIRED", "Only recipients can create food requests");
        }
        OrganizationEntity recipientOrg = organizationPolicy.requireApprovedOrganization(
            user.userId(), OrganizationType.RECIPIENT_ORG);

        Instant now = clock.instant();
        if (!dto.neededBy().isAfter(now)) {
            throw ApiException.unprocessable("INVALID_NEEDED_BY", "Needed-by time must be in the future");
        }
        if (dto.targetDonorOrgId() != null) {
            OrganizationEntity target = organizationRepository.findById(dto.targetDonorOrgId())
                .orElseThrow(() -> ApiException.notFound("Target donor organization not found"));
            if (target.getType() != OrganizationType.DONOR_ORG
                || target.getVerificationStatus() != VerificationStatus.APPROVED) {
                throw ApiException.unprocessable("INVALID_TARGET_DONOR",
                    "Target donor must be an approved donor organization");
            }
        }

        FoodRequestEntity req = new FoodRequestEntity();
        req.setRecipientOrgId(recipientOrg.getId());
        req.setCreatedByUserId(user.userId());
        req.setTargetDonorOrgId(dto.targetDonorOrgId());
        req.setAreaId(dto.areaId() != null ? dto.areaId() : recipientOrg.getAreaId());
        req.setAreaName(dto.areaName() != null && !dto.areaName().isBlank()
            ? dto.areaName().trim() : recipientOrg.getServiceArea());
        req.setTitle(dto.title().trim());
        req.setFoodCategory(dto.foodCategory().trim());
        req.setRequiredQty(dto.requiredQty());
        req.setFulfilledQty(BigDecimal.ZERO);
        req.setUnit(dto.unit());
        req.setPeopleCount(dto.peopleCount());
        req.setNeededBy(dto.neededBy());
        req.setDietaryNotes(dto.dietaryNotes() != null && !dto.dietaryNotes().isBlank()
            ? dto.dietaryNotes().trim() : null);
        req.setUrgency(dto.urgency() != null ? dto.urgency() : RequestUrgency.MEDIUM);
        req.setCrossRegionEnabled(Boolean.TRUE.equals(dto.crossRegionEnabled()));
        req.setStatus(FoodRequestStatus.OPEN);
        req.setCreatedAt(now);
        req.setUpdatedAt(now);
        req = requestRepository.save(req);

        domainEventWriter.record("FOOD_REQUEST", String.valueOf(req.getId()), user.userId(),
            null, req.getStatus().name(),
            Map.of("requiredQty", req.getRequiredQty(), "unit", req.getUnit().name(),
                "crossRegion", req.isCrossRegionEnabled()));

        if (req.getTargetDonorOrgId() != null) {
            List<Long> donorUsers = memberRepository.findByIdOrgId(req.getTargetDonorOrgId()).stream()
                .map(m -> m.getId().getUserId()).toList();
            outboxWriter.enqueue(
                "DIRECT_REQUEST:" + req.getId(),
                "DIRECT_FOOD_REQUEST",
                donorUsers,
                "Direct food request from " + recipientOrg.getName(),
                recipientOrg.getName() + " requested " + req.getRequiredQty() + " " + req.getUnit()
                    + " (" + req.getTitle() + ").",
                Map.of("requestId", req.getId())
            );
        }

        return toDto(req);
    }

    @Transactional(readOnly = true)
    public List<FoodRequestViewDto> list(AuthenticatedUser user, Boolean crossRegionOnly) {
        List<FoodRequestEntity> list;
        if (user.role() == UserRole.RECIPIENT) {
            OrganizationEntity org = organizationPolicy.requireUserOrganization(
                user.userId(), OrganizationType.RECIPIENT_ORG);
            list = requestRepository.findByRecipientOrgIdOrderByCreatedAtDesc(org.getId());
        } else if (Boolean.TRUE.equals(crossRegionOnly)) {
            list = requestRepository.findByCrossRegionEnabledTrueAndStatusInOrderByNeededByAsc(ACTIVE_STATUSES);
        } else if (user.role() == UserRole.DONOR) {
            OrganizationEntity donorOrg = organizationPolicy.requireUserOrganization(
                user.userId(), OrganizationType.DONOR_ORG);
            list = requestRepository.findByStatusInOrderByNeededByAsc(ACTIVE_STATUSES).stream()
                .filter(r -> r.getTargetDonorOrgId() == null || r.getTargetDonorOrgId().equals(donorOrg.getId()))
                .toList();
        } else {
            list = requestRepository.findByStatusInOrderByNeededByAsc(ACTIVE_STATUSES).stream()
                .filter(r -> r.getTargetDonorOrgId() == null)
                .toList();
        }
        return toDtoList(list);
    }

    @Transactional
    public FoodRequestViewDto escalateCrossRegion(AuthenticatedUser user, Long requestId) {
        if (user.role() != UserRole.RECIPIENT) {
            throw ApiException.forbidden("RECIPIENT_REQUIRED", "Only recipients can escalate requests");
        }
        OrganizationEntity recipientOrg = organizationPolicy.requireUserOrganization(
            user.userId(), OrganizationType.RECIPIENT_ORG);
        FoodRequestEntity req = requestRepository.findById(requestId)
            .filter(r -> r.getRecipientOrgId().equals(recipientOrg.getId()))
            .orElseThrow(() -> ApiException.notFound("Food request not found"));
        req.setCrossRegionEnabled(true);
        req.setUpdatedAt(clock.instant());
        req = requestRepository.save(req);
        return toDto(req);
    }

    @Transactional
    public FoodRequestViewDto.OfferViewDto submitOffer(AuthenticatedUser user, Long requestId, CreateOfferDto dto) {
        if (user.role() != UserRole.DONOR) {
            throw ApiException.forbidden("DONOR_REQUIRED", "Only approved donors can submit request offers");
        }
        OrganizationEntity donorOrg = organizationPolicy.requireApprovedOrganization(
            user.userId(), OrganizationType.DONOR_ORG);
        FoodRequestEntity req = requestRepository.findById(requestId)
            .orElseThrow(() -> ApiException.notFound("Food request not found"));

        if (req.getTargetDonorOrgId() != null && !req.getTargetDonorOrgId().equals(donorOrg.getId())) {
            throw ApiException.notFound("Food request not found");
        }
        if (!ACTIVE_STATUSES.contains(req.getStatus())) {
            throw ApiException.conflict("REQUEST_NOT_ACTIVE", "Food request is " + req.getStatus());
        }
        if (dto.offeredQty().compareTo(req.getRemainingQty()) > 0) {
            throw ApiException.conflict("OFFER_EXCEEDS_REMAINING",
                "Offered quantity exceeds remaining unmet demand (" + req.getRemainingQty() + ")");
        }

        Instant now = clock.instant();
        FoodRequestOfferEntity offer = new FoodRequestOfferEntity();
        offer.setRequestId(requestId);
        offer.setDonorOrgId(donorOrg.getId());
        offer.setOfferedByUserId(user.userId());
        offer.setOfferedQty(dto.offeredQty());
        offer.setUnit(req.getUnit());
        offer.setNotes(dto.notes() != null && !dto.notes().isBlank() ? dto.notes().trim() : null);
        offer.setStatus(OfferStatus.PENDING);
        offer.setListingId(dto.existingListingId());
        offer.setCreatedAt(now);
        offer.setUpdatedAt(now);
        offer = offerRepository.save(offer);

        List<Long> recUsers = memberRepository.findByIdOrgId(req.getRecipientOrgId()).stream()
            .map(m -> m.getId().getUserId()).toList();
        outboxWriter.enqueue(
            "REQUEST_OFFER:" + offer.getId(),
            "FOOD_REQUEST_OFFER",
            recUsers,
            "Offer received for \"" + req.getTitle() + "\"",
            donorOrg.getName() + " offered " + offer.getOfferedQty() + " " + offer.getUnit() + ".",
            Map.of("requestId", req.getId(), "offerId", offer.getId())
        );

        return toOfferDto(offer, Map.of(donorOrg.getId(), donorOrg.getName()));
    }

    @Transactional
    public FoodRequestViewDto acceptOffer(AuthenticatedUser user, Long requestId, Long offerId) {
        if (user.role() != UserRole.RECIPIENT) {
            throw ApiException.forbidden("RECIPIENT_REQUIRED", "Only recipients can accept offers");
        }
        OrganizationEntity recipientOrg = organizationPolicy.requireApprovedOrganization(
            user.userId(), OrganizationType.RECIPIENT_ORG);
        FoodRequestEntity req = requestRepository.findById(requestId)
            .filter(r -> r.getRecipientOrgId().equals(recipientOrg.getId()))
            .orElseThrow(() -> ApiException.notFound("Food request not found"));

        FoodRequestOfferEntity offer = offerRepository.findById(offerId)
            .filter(o -> o.getRequestId().equals(requestId))
            .orElseThrow(() -> ApiException.notFound("Offer not found"));
        if (offer.getStatus() != OfferStatus.PENDING) {
            throw ApiException.conflict("OFFER_ALREADY_PROCESSED", "Offer is already " + offer.getStatus());
        }
        if (offer.getOfferedQty().compareTo(req.getRemainingQty()) > 0) {
            throw ApiException.conflict("OFFER_EXCEEDS_REMAINING",
                "Offer exceeds remaining unmet demand");
        }

        Instant now = clock.instant();
        OrganizationEntity donorOrg = organizationRepository.findById(offer.getDonorOrgId())
            .orElseThrow(() -> ApiException.notFound("Donor organization not found"));

        FoodListingEntity listing;
        if (offer.getListingId() != null) {
            listing = listingRepository.findByIdForUpdate(offer.getListingId())
                .orElseThrow(() -> ApiException.notFound("Linked listing not found"));
            if (listing.getAvailableQty().compareTo(offer.getOfferedQty()) < 0) {
                throw ApiException.conflict("INSUFFICIENT_QUANTITY", "Linked listing no longer has sufficient quantity");
            }
            listing.setReservedQty(listing.getReservedQty().add(offer.getOfferedQty()));
            listing.setUpdatedAt(now);
            listing = listingRepository.save(listing);
        } else {
            listing = new FoodListingEntity();
            listing.setDonorOrgId(donorOrg.getId());
            listing.setCreatedByUserId(offer.getOfferedByUserId());
            listing.setTitle(req.getTitle() + " (Request Offer)");
            listing.setCategory(req.getFoodCategory());
            listing.setQuantity(offer.getOfferedQty());
            listing.setReservedQty(offer.getOfferedQty());
            listing.setUnit(offer.getUnit());
            listing.setPreparedAt(now);
            listing.setExpiryAt(req.getNeededBy());
            listing.setStorageNotes("Fulfilling food request #" + req.getId());
            listing.setAllergenStatus(AllergenStatus.UNKNOWN);
            listing.setStatus(ListingStatus.AVAILABLE);
            listing.setSourceType("DONOR");
            listing.setPickupArea(donorOrg.getServiceArea() != null ? donorOrg.getServiceArea() : req.getAreaName());
            listing.setPickupAddress(donorOrg.getContact() != null ? donorOrg.getContact() : "Donor pickup location");
            listing.setAttestedByUserId(offer.getOfferedByUserId());
            listing.setAttestedAt(now);
            listing.setAttestationVersion(properties.getWorkflow().getAttestationVersion());
            listing.setPublishedAt(now);
            listing.setCreatedAt(now);
            listing.setUpdatedAt(now);
            listing = listingRepository.save(listing);
        }

        String rawCode = confirmationCodeService.generateCode();
        ReservationEntity reservation = new ReservationEntity();
        reservation.setListingId(listing.getId());
        reservation.setRecipientOrgId(recipientOrg.getId());
        reservation.setCreatedByUserId(user.userId());
        reservation.setRequestedQty(offer.getOfferedQty());
        reservation.setStatus(ReservationStatus.RESERVED);
        Instant holdCap = now.plus(properties.getWorkflow().getHoldWindowHours(), ChronoUnit.HOURS);
        reservation.setHoldExpiresAt(holdCap.isBefore(listing.getExpiryAt()) ? holdCap : listing.getExpiryAt());
        reservation.setConfirmationCodeHash(confirmationCodeService.hmacHex(rawCode));
        reservation.setCreatedAt(now);
        reservation.setUpdatedAt(now);
        reservation = reservationRepository.save(reservation);

        offer.setStatus(OfferStatus.ACCEPTED);
        offer.setListingId(listing.getId());
        offer.setReservationId(reservation.getId());
        offer.setUpdatedAt(now);
        offerRepository.save(offer);

        req.setFulfilledQty(req.getFulfilledQty().add(offer.getOfferedQty()));
        req.setStatus(req.getFulfilledQty().compareTo(req.getRequiredQty()) >= 0
            ? FoodRequestStatus.FULFILLED : FoodRequestStatus.PARTIALLY_FULFILLED);
        req.setUpdatedAt(now);
        req = requestRepository.save(req);

        domainEventWriter.record("FOOD_REQUEST", String.valueOf(req.getId()), user.userId(),
            null, req.getStatus().name(),
            Map.of("offerId", offer.getId(), "reservationId", reservation.getId()));

        return toDto(req);
    }

    private FoodRequestViewDto toDto(FoodRequestEntity req) {
        List<FoodRequestOfferEntity> offers = offerRepository.findByRequestIdOrderByCreatedAtDesc(req.getId());
        Set<Long> orgIds = new HashSet<>();
        orgIds.add(req.getRecipientOrgId());
        if (req.getTargetDonorOrgId() != null) {
            orgIds.add(req.getTargetDonorOrgId());
        }
        offers.forEach(o -> orgIds.add(o.getDonorOrgId()));
        Map<Long, String> orgNames = loadOrgNames(orgIds);
        return buildDto(req, offers, orgNames);
    }

    private List<FoodRequestViewDto> toDtoList(List<FoodRequestEntity> requests) {
        if (requests.isEmpty()) {
            return List.of();
        }
        Set<Long> requestIds = requests.stream()
            .map(FoodRequestEntity::getId)
            .collect(Collectors.toSet());
        Map<Long, List<FoodRequestOfferEntity>> offersByRequestId = offerRepository
            .findByRequestIdInOrderByCreatedAtDesc(requestIds).stream()
            .collect(Collectors.groupingBy(FoodRequestOfferEntity::getRequestId));

        Set<Long> orgIds = new HashSet<>();
        for (FoodRequestEntity req : requests) {
            orgIds.add(req.getRecipientOrgId());
            if (req.getTargetDonorOrgId() != null) {
                orgIds.add(req.getTargetDonorOrgId());
            }
        }
        offersByRequestId.values().forEach(offers ->
            offers.forEach(o -> orgIds.add(o.getDonorOrgId())));
        Map<Long, String> orgNames = loadOrgNames(orgIds);

        return requests.stream()
            .map(req -> buildDto(req, offersByRequestId.getOrDefault(req.getId(), List.of()), orgNames))
            .toList();
    }

    private Map<Long, String> loadOrgNames(Set<Long> orgIds) {
        if (orgIds.isEmpty()) {
            return Map.of();
        }
        return organizationRepository.findAllById(orgIds).stream()
            .collect(Collectors.toMap(OrganizationEntity::getId, OrganizationEntity::getName));
    }

    private FoodRequestViewDto buildDto(FoodRequestEntity req, List<FoodRequestOfferEntity> offers,
                                        Map<Long, String> orgNames) {
        String recName = orgNames.getOrDefault(
            req.getRecipientOrgId(), "Recipient #" + req.getRecipientOrgId());
        String targetName = req.getTargetDonorOrgId() == null ? null : orgNames.get(req.getTargetDonorOrgId());
        List<FoodRequestViewDto.OfferViewDto> offerDtos = offers.stream()
            .map(o -> toOfferDto(o, orgNames))
            .toList();

        return new FoodRequestViewDto(
            req.getId(),
            req.getRecipientOrgId(),
            recName,
            req.getTargetDonorOrgId(),
            targetName,
            req.getAreaId(),
            req.getAreaName(),
            req.getTitle(),
            req.getFoodCategory(),
            req.getRequiredQty(),
            req.getFulfilledQty(),
            req.getRemainingQty(),
            req.getUnit(),
            req.getPeopleCount(),
            req.getNeededBy(),
            req.getDietaryNotes(),
            req.getUrgency(),
            req.isCrossRegionEnabled(),
            req.getStatus(),
            req.getCreatedAt(),
            offerDtos
        );
    }

    private FoodRequestViewDto.OfferViewDto toOfferDto(FoodRequestOfferEntity o, Map<Long, String> orgNames) {
        String donorName = orgNames.getOrDefault(o.getDonorOrgId(), "Donor #" + o.getDonorOrgId());
        return new FoodRequestViewDto.OfferViewDto(
            o.getId(), o.getRequestId(), o.getDonorOrgId(), donorName,
            o.getOfferedQty(), o.getUnit(), o.getNotes(), o.getStatus(),
            o.getListingId(), o.getReservationId(), o.getCreatedAt());
    }
}

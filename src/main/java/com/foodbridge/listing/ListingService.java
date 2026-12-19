package com.foodbridge.listing;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.auth.UserRole;
import com.foodbridge.common.api.ApiException;
import com.foodbridge.common.audit.DomainEventWriter;
import com.foodbridge.common.config.FoodBridgeProperties;
import com.foodbridge.listing.dto.CreateListingRequest;
import com.foodbridge.listing.dto.ListingDto;
import com.foodbridge.listing.dto.PublishListingRequest;
import com.foodbridge.listing.dto.UpdateListingRequest;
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
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListingService {
    private static final List<ReservationStatus> ACTIVE_RESERVATION_STATUSES = List.of(
        ReservationStatus.RESERVED, ReservationStatus.PICKUP_CONFIRMED);

    private final FoodListingRepository listingRepository;
    private final ListingAllergenRepository allergenRepository;
    private final ListingChangeRequestRepository changeRequestRepository;
    private final ReservationRepository reservationRepository;
    private final OrganizationPolicy organizationPolicy;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final ListingPolicy listingPolicy;
    private final DomainEventWriter domainEventWriter;
    private final OutboxWriter outboxWriter;
    private final FoodBridgeProperties properties;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Transactional
    public ListingDto create(AuthenticatedUser user, CreateListingRequest request) {
        if (user.role() != UserRole.DONOR) {
            throw ApiException.forbidden("DONOR_REQUIRED", "Only donors can create food listings");
        }
        OrganizationEntity donorOrg = organizationPolicy.requireApprovedOrganization(
            user.userId(), OrganizationType.DONOR_ORG);

        Instant now = clock.instant();
        listingPolicy.validateDeadlinesAndQuantity(request.quantity(), request.preparedAt(), request.expiryAt(), now);

        FoodListingEntity listing = new FoodListingEntity();
        listing.setDonorOrgId(donorOrg.getId());
        listing.setCreatedByUserId(user.userId());
        listing.setTitle(request.title().trim());
        listing.setCategory(request.category().trim());
        listing.setQuantity(request.quantity());
        listing.setUnit(request.unit());
        listing.setReservedQty(BigDecimal.ZERO);
        listing.setPreparedAt(request.preparedAt());
        listing.setExpiryAt(request.expiryAt());
        listing.setStorageNotes(trimOrNull(request.storageNotes()));
        listing.setAllergenStatus(request.allergenStatus());
        listing.setStatus(ListingStatus.DRAFT);
        listing.setPickupArea(trimOrNull(request.pickupArea()));
        listing.setPickupAddress(trimOrNull(request.pickupAddress()));
        listing.setPhotoUrl(trimOrNull(request.photoUrl()));
        listing.setCreatedAt(now);
        listing.setUpdatedAt(now);

        boolean shouldPublish = request.publish() == null || request.publish();
        List<String> normalizedAllergens = normalizeAllergens(request.allergens());
        if (shouldPublish) {
            listingPolicy.validateMandatorySafetyFields(
                listing, normalizedAllergens, Boolean.TRUE.equals(request.attestationAccepted()), now);
            listing.setStatus(ListingStatus.AVAILABLE);
            listing.setPublishedAt(now);
            listing.setAttestedByUserId(user.userId());
            listing.setAttestedAt(now);
            listing.setAttestationVersion(properties.getWorkflow().getAttestationVersion());
        }

        listing = listingRepository.save(listing);
        saveAllergens(listing.getId(), listing.getAllergenStatus(), normalizedAllergens);

        domainEventWriter.record("LISTING", String.valueOf(listing.getId()), user.userId(),
            null, listing.getStatus().name(),
            Map.of("title", listing.getTitle(), "quantity", listing.getQuantity(), "unit", listing.getUnit().name()));

        if (listing.getStatus() == ListingStatus.AVAILABLE) {
            notifyEligibleRecipients(listing);
        }

        return toDto(listing);
    }

    @Transactional
    public ListingDto publish(AuthenticatedUser user, Long listingId, PublishListingRequest request) {
        FoodListingEntity listing = listingRepository.findById(listingId)
            .orElseThrow(() -> ApiException.notFound("Listing not found"));
        listingPolicy.requireDonorOwner(user, listing);
        organizationPolicy.requireApprovedOrganization(user.userId(), OrganizationType.DONOR_ORG);

        if (listing.getStatus() != ListingStatus.DRAFT) {
            throw ApiException.conflict("INVALID_STATE_TRANSITION",
                "Only DRAFT listings can be published (current: " + listing.getStatus() + ")");
        }

        Instant now = clock.instant();
        List<String> allergens = allergenRepository.findByIdListingId(listingId).stream()
            .map(a -> a.getId().getAllergen())
            .toList();
        listingPolicy.validateMandatorySafetyFields(listing, allergens, request.attestationAccepted(), now);

        listing.setStatus(ListingStatus.AVAILABLE);
        listing.setPublishedAt(now);
        listing.setAttestedByUserId(user.userId());
        listing.setAttestedAt(now);
        listing.setAttestationVersion(properties.getWorkflow().getAttestationVersion());
        listing.setUpdatedAt(now);
        listing = listingRepository.save(listing);

        domainEventWriter.record("LISTING", String.valueOf(listing.getId()), user.userId(),
            ListingStatus.DRAFT.name(), ListingStatus.AVAILABLE.name(), Map.of());
        notifyEligibleRecipients(listing);

        return toDto(listing);
    }

    @Transactional(readOnly = true)
    public Page<ListingDto> search(AuthenticatedUser user,
                                   ListingStatus status,
                                   String area,
                                   String category,
                                   BigDecimal minQty,
                                   AllergenStatus allergenStatus,
                                   List<String> excludeAllergens,
                                   Instant expiringBefore,
                                   String q,
                                   Boolean mine,
                                   int page,
                                   int size,
                                   String sort) {
        Long callerOrgId = memberRepository.findFirstByIdUserId(user.userId())
            .map(m -> m.getId().getOrgId())
            .orElse(null);

        Sort sorting = "newest".equalsIgnoreCase(sort)
            ? Sort.by(Sort.Direction.DESC, "createdAt")
            : Sort.by(Sort.Direction.ASC, "expiryAt");
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), sorting);

        Specification<FoodListingEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (Boolean.TRUE.equals(mine)) {
                if (callerOrgId == null) {
                    predicates.add(cb.disjunction());
                } else {
                    predicates.add(cb.equal(root.get("donorOrgId"), callerOrgId));
                }
            } else if (user.role() == UserRole.DONOR && callerOrgId != null) {
                if (status != null) {
                    predicates.add(cb.equal(root.get("status"), status));
                    if (status != ListingStatus.AVAILABLE) {
                        predicates.add(cb.equal(root.get("donorOrgId"), callerOrgId));
                    }
                } else {
                    predicates.add(cb.or(
                        cb.equal(root.get("status"), ListingStatus.AVAILABLE),
                        cb.equal(root.get("donorOrgId"), callerOrgId)
                    ));
                }
            } else if (user.role() == UserRole.ADMIN) {
                if (status != null) {
                    predicates.add(cb.equal(root.get("status"), status));
                }
            } else {
                predicates.add(cb.equal(root.get("status"), status != null ? status : ListingStatus.AVAILABLE));
            }

            if (area != null && !area.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("pickupArea")), "%" + area.trim().toLowerCase() + "%"));
            }
            if (category != null && !category.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("category")), category.trim().toLowerCase()));
            }
            if (minQty != null && minQty.compareTo(BigDecimal.ZERO) > 0) {
                predicates.add(cb.greaterThanOrEqualTo(
                    cb.diff(root.get("quantity"), root.get("reservedQty")), minQty));
            }
            if (allergenStatus != null) {
                predicates.add(cb.equal(root.get("allergenStatus"), allergenStatus));
            }
            if (expiringBefore != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("expiryAt"), expiringBefore));
            }
            if (q != null && !q.isBlank()) {
                String pattern = "%" + q.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("title")), pattern),
                    cb.like(cb.lower(root.get("category")), pattern),
                    cb.like(cb.lower(root.get("pickupArea")), pattern)
                ));
            }
            if (excludeAllergens != null && !excludeAllergens.isEmpty()) {
                List<String> lowerExcluded = excludeAllergens.stream()
                    .filter(Objects::nonNull)
                    .map(s -> s.trim().toLowerCase())
                    .filter(s -> !s.isEmpty())
                    .toList();
                if (!lowerExcluded.isEmpty() && query != null) {
                    Subquery<Long> sub = query.subquery(Long.class);
                    Root<ListingAllergenEntity> allergenRoot = sub.from(ListingAllergenEntity.class);
                    sub.select(allergenRoot.get("id").get("listingId"))
                        .where(cb.and(
                            cb.equal(allergenRoot.get("id").get("listingId"), root.get("id")),
                            cb.lower(allergenRoot.get("id").get("allergen")).in(lowerExcluded)
                        ));
                    predicates.add(cb.not(cb.exists(sub)));
                }
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<FoodListingEntity> result = listingRepository.findAll(spec, pageable);
        return new PageImpl<>(toDtoList(result.getContent()), pageable, result.getTotalElements());
    }

    @Transactional(readOnly = true)
    public ListingDto getById(AuthenticatedUser user, Long listingId) {
        FoodListingEntity listing = listingRepository.findById(listingId)
            .orElseThrow(() -> ApiException.notFound("Listing not found"));

        if (listing.getStatus() == ListingStatus.DRAFT && user.role() != UserRole.ADMIN) {
            if (!memberRepository.existsByIdOrgIdAndIdUserId(listing.getDonorOrgId(), user.userId())) {
                throw ApiException.notFound("Listing not found");
            }
        }
        return toDto(listing);
    }

    @Transactional
    public ListingDto update(AuthenticatedUser user, Long listingId, UpdateListingRequest request) {
        FoodListingEntity listing = listingRepository.findById(listingId)
            .orElseThrow(() -> ApiException.notFound("Listing not found"));
        listingPolicy.requireDonorOwner(user, listing);
        organizationPolicy.requireApprovedOrganization(user.userId(), OrganizationType.DONOR_ORG);

        if (listing.getStatus() == ListingStatus.CANCELLED || listing.getStatus() == ListingStatus.EXPIRED) {
            throw ApiException.conflict("LISTING_TERMINAL",
                "Cannot modify a listing in status " + listing.getStatus());
        }
        if (request.version() != null && !Objects.equals(request.version(), listing.getVersion())) {
            throw ApiException.conflict("CONCURRENT_MODIFICATION",
                "Listing was modified concurrently. Please refresh and retry.");
        }

        Instant now = clock.instant();
        listingPolicy.validateDeadlinesAndQuantity(request.quantity(), request.preparedAt(), request.expiryAt(), now);
        List<String> newAllergens = normalizeAllergens(request.allergens());
        if (request.quantity().compareTo(listing.getReservedQty()) < 0) {
            throw ApiException.conflict("QUANTITY_BELOW_RESERVED",
                "Quantity cannot be reduced below already reserved quantity (" + listing.getReservedQty() + ")");
        }

        List<ReservationEntity> activeReservations = reservationRepository.findByListingIdAndStatusIn(
            listingId, ACTIVE_RESERVATION_STATUSES);

        if (activeReservations.isEmpty()) {
            applyListingUpdate(listing, request, newAllergens, now);
            if (listing.getStatus() == ListingStatus.AVAILABLE) {
                listingPolicy.validateMandatorySafetyFields(listing, newAllergens, true, now);
            }
            listing = listingRepository.save(listing);
            domainEventWriter.record("LISTING", String.valueOf(listing.getId()), user.userId(),
                listing.getStatus().name(), listing.getStatus().name(), Map.of("updated", true));
            return toDto(listing);
        }

        Map<String, Object> proposed = new LinkedHashMap<>();
        proposed.put("title", request.title().trim());
        proposed.put("category", request.category().trim());
        proposed.put("quantity", request.quantity());
        proposed.put("unit", request.unit().name());
        proposed.put("preparedAt", request.preparedAt());
        proposed.put("expiryAt", request.expiryAt());
        proposed.put("storageNotes", trimOrNull(request.storageNotes()));
        proposed.put("allergenStatus", request.allergenStatus().name());
        proposed.put("allergens", newAllergens);
        proposed.put("pickupArea", trimOrNull(request.pickupArea()));
        proposed.put("pickupAddress", trimOrNull(request.pickupAddress()));
        proposed.put("photoUrl", trimOrNull(request.photoUrl()));

        ListingChangeRequestEntity changeRequest = new ListingChangeRequestEntity();
        changeRequest.setListingId(listingId);
        changeRequest.setProposedByUserId(user.userId());
        changeRequest.setChangesJson(serializeMap(proposed));
        changeRequest.setStatus(ChangeRequestStatus.PENDING);
        changeRequest.setCreatedAt(now);
        changeRequest = changeRequestRepository.save(changeRequest);

        Set<Long> recipientOrgIds = activeReservations.stream()
            .map(ReservationEntity::getRecipientOrgId)
            .collect(Collectors.toSet());
        List<Long> recipientUserIds = memberRepository.findByIdOrgIdIn(recipientOrgIds).stream()
            .map(m -> m.getId().getUserId())
            .distinct()
            .toList();
        outboxWriter.enqueue(
            "LISTING_CHANGE:" + listingId + ":" + changeRequest.getId(),
            "LISTING_CHANGE_REQUESTED",
            recipientUserIds,
            "Reserved listing update requires acknowledgement",
            "Donor proposed changes to \"" + listing.getTitle() + "\". Please review and acknowledge.",
            Map.of("listingId", listingId, "changeRequestId", changeRequest.getId())
        );

        domainEventWriter.record("LISTING", String.valueOf(listing.getId()), user.userId(),
            listing.getStatus().name(), listing.getStatus().name(),
            Map.of("changeRequestId", changeRequest.getId()));

        return toDto(listing);
    }

    @Transactional
    public ListingDto respondToChangeRequest(AuthenticatedUser user, Long listingId, Long requestId, boolean accept) {
        FoodListingEntity listing = listingRepository.findById(listingId)
            .orElseThrow(() -> ApiException.notFound("Listing not found"));
        ListingChangeRequestEntity changeRequest = changeRequestRepository.findById(requestId)
            .filter(cr -> cr.getListingId().equals(listingId))
            .orElseThrow(() -> ApiException.notFound("Change request not found"));

        OrganizationEntity recipientOrg = organizationPolicy.requireUserOrganization(
            user.userId(), OrganizationType.RECIPIENT_ORG);
        boolean hasActiveReservation = reservationRepository.findByListingIdAndStatusIn(
            listingId, ACTIVE_RESERVATION_STATUSES).stream()
            .anyMatch(r -> r.getRecipientOrgId().equals(recipientOrg.getId()));
        if (!hasActiveReservation) {
            throw ApiException.notFound("Change request not found");
        }
        if (changeRequest.getStatus() != ChangeRequestStatus.PENDING) {
            throw ApiException.conflict("CHANGE_REQUEST_ALREADY_RESOLVED",
                "Change request is already " + changeRequest.getStatus());
        }

        Instant now = clock.instant();
        changeRequest.setAcknowledgedByUserId(user.userId());
        changeRequest.setResolvedAt(now);

        if (accept) {
            Map<String, Object> changes = deserializeMap(changeRequest.getChangesJson());
            applyMapChanges(listing, changes, now);
            listing = listingRepository.save(listing);
            changeRequest.setStatus(ChangeRequestStatus.ACKNOWLEDGED);
        } else {
            changeRequest.setStatus(ChangeRequestStatus.REJECTED);
        }
        changeRequestRepository.save(changeRequest);

        List<Long> donorUsers = memberRepository.findByIdOrgId(listing.getDonorOrgId()).stream()
            .map(m -> m.getId().getUserId()).toList();
        outboxWriter.enqueue(
            "CHANGE_RESOLVED:" + changeRequest.getId() + ":" + changeRequest.getStatus(),
            "LISTING_CHANGE_RESOLVED",
            donorUsers,
            "Listing change request " + changeRequest.getStatus(),
            "Recipient " + changeRequest.getStatus().name().toLowerCase() + " proposed changes to \"" + listing.getTitle() + "\".",
            Map.of("listingId", listingId, "changeRequestId", changeRequest.getId())
        );
        return toDto(listing);
    }

    @Transactional
    public ListingDto cancel(AuthenticatedUser user, Long listingId) {
        FoodListingEntity listing = listingRepository.findByIdForUpdate(listingId)
            .orElseThrow(() -> ApiException.notFound("Listing not found"));
        listingPolicy.requireDonorOwner(user, listing);

        if (listing.getStatus() == ListingStatus.CANCELLED || listing.getStatus() == ListingStatus.EXPIRED) {
            throw ApiException.conflict("LISTING_ALREADY_TERMINAL",
                "Listing is already " + listing.getStatus());
        }

        List<ReservationEntity> reservations = reservationRepository.findByListingId(listingId);
        boolean hasCollectedOrVerified = reservations.stream().anyMatch(r ->
            r.getStatus() == ReservationStatus.COLLECTED || r.getStatus() == ReservationStatus.VERIFIED);
        if (hasCollectedOrVerified) {
            throw ApiException.conflict("LISTING_HAS_COLLECTED_RESERVATIONS",
                "Cannot cancel a listing with collected or verified pickups");
        }

        Instant now = clock.instant();
        String from = listing.getStatus().name();
        listing.setStatus(ListingStatus.CANCELLED);
        listing.setCancelledAt(now);
        listing.setUpdatedAt(now);
        listing.setReservedQty(BigDecimal.ZERO);
        listing = listingRepository.save(listing);

        List<ReservationEntity> toCancel = new ArrayList<>();
        Set<Long> recipientOrgIds = new java.util.HashSet<>();
        for (ReservationEntity reservation : reservations) {
            if (reservation.getStatus() == ReservationStatus.RESERVED
                || reservation.getStatus() == ReservationStatus.PICKUP_CONFIRMED) {
                String resFrom = reservation.getStatus().name();
                reservation.setStatus(ReservationStatus.CANCELLED);
                reservation.setUpdatedAt(now);
                toCancel.add(reservation);
                domainEventWriter.record("RESERVATION", String.valueOf(reservation.getId()), user.userId(),
                    resFrom, ReservationStatus.CANCELLED.name(), Map.of("reason", "LISTING_CANCELLED"));
                recipientOrgIds.add(reservation.getRecipientOrgId());
            }
        }
        if (!toCancel.isEmpty()) {
            reservationRepository.saveAll(toCancel);
        }
        List<Long> recipientUsers = recipientOrgIds.isEmpty() ? List.of()
            : memberRepository.findByIdOrgIdIn(recipientOrgIds).stream()
                .map(m -> m.getId().getUserId())
                .distinct()
                .toList();

        if (!recipientUsers.isEmpty()) {
            outboxWriter.enqueue(
                "LISTING_CANCELLED:" + listingId,
                "LISTING_CANCELLED",
                recipientUsers,
                "Listing cancelled by donor",
                "\"" + listing.getTitle() + "\" was cancelled by the donor.",
                Map.of("listingId", listingId)
            );
        }

        domainEventWriter.record("LISTING", String.valueOf(listing.getId()), user.userId(),
            from, ListingStatus.CANCELLED.name(), Map.of());

        return toDto(listing);
    }

    private void applyListingUpdate(FoodListingEntity listing, UpdateListingRequest request,
                                    List<String> allergens, Instant now) {
        listing.setTitle(request.title().trim());
        listing.setCategory(request.category().trim());
        listing.setQuantity(request.quantity());
        listing.setUnit(request.unit());
        listing.setPreparedAt(request.preparedAt());
        listing.setExpiryAt(request.expiryAt());
        listing.setStorageNotes(trimOrNull(request.storageNotes()));
        listing.setAllergenStatus(request.allergenStatus());
        listing.setPickupArea(trimOrNull(request.pickupArea()));
        listing.setPickupAddress(trimOrNull(request.pickupAddress()));
        listing.setPhotoUrl(trimOrNull(request.photoUrl()));
        listing.setUpdatedAt(now);
        saveAllergens(listing.getId(), listing.getAllergenStatus(), allergens);
    }

    @SuppressWarnings("unchecked")
    private void applyMapChanges(FoodListingEntity listing, Map<String, Object> changes, Instant now) {
        listing.setTitle(String.valueOf(changes.get("title")));
        listing.setCategory(String.valueOf(changes.get("category")));
        BigDecimal newQty = new BigDecimal(String.valueOf(changes.get("quantity")));
        if (newQty.compareTo(listing.getReservedQty()) < 0) {
            throw ApiException.conflict("QUANTITY_BELOW_RESERVED",
                "Cannot apply change request: quantity below reserved quantity");
        }
        listing.setQuantity(newQty);
        listing.setUnit(ListingUnit.valueOf(String.valueOf(changes.get("unit"))));
        if (changes.get("preparedAt") != null) {
            listing.setPreparedAt(Instant.parse(String.valueOf(changes.get("preparedAt"))));
        }
        listing.setExpiryAt(Instant.parse(String.valueOf(changes.get("expiryAt"))));
        listing.setStorageNotes((String) changes.get("storageNotes"));
        listing.setAllergenStatus(AllergenStatus.valueOf(String.valueOf(changes.get("allergenStatus"))));
        listing.setPickupArea((String) changes.get("pickupArea"));
        listing.setPickupAddress((String) changes.get("pickupAddress"));
        listing.setPhotoUrl((String) changes.get("photoUrl"));
        listing.setUpdatedAt(now);
        List<String> allergens = (List<String>) changes.getOrDefault("allergens", List.of());
        saveAllergens(listing.getId(), listing.getAllergenStatus(), allergens);
    }

    private void saveAllergens(Long listingId, AllergenStatus status, List<String> allergens) {
        allergenRepository.deleteByIdListingId(listingId);
        if (status == AllergenStatus.DECLARED && allergens != null) {
            for (String allergen : allergens) {
                allergenRepository.save(new ListingAllergenEntity(new ListingAllergenId(listingId, allergen)));
            }
        }
    }

    private void notifyEligibleRecipients(FoodListingEntity listing) {
        List<OrganizationEntity> recipients = organizationRepository.findByTypeAndVerificationStatus(
            OrganizationType.RECIPIENT_ORG, VerificationStatus.APPROVED);
        if (recipients.isEmpty()) {
            return;
        }
        Set<Long> allRecipientOrgIds = recipients.stream()
            .map(OrganizationEntity::getId)
            .collect(Collectors.toSet());
        Map<Long, List<Long>> userIdsByOrg = memberRepository.findByIdOrgIdIn(allRecipientOrgIds).stream()
            .collect(Collectors.groupingBy(
                m -> m.getId().getOrgId(),
                Collectors.mapping(m -> m.getId().getUserId(), Collectors.toList())));

        List<Long> userIds = recipients.stream()
            .filter(org -> listing.getPickupArea() == null || org.getServiceArea() == null
                || org.getServiceArea().isBlank()
                || org.getServiceArea().equalsIgnoreCase(listing.getPickupArea()))
            .flatMap(org -> userIdsByOrg.getOrDefault(org.getId(), List.of()).stream())
            .distinct()
            .toList();

        if (userIds.isEmpty()) {
            userIds = userIdsByOrg.values().stream()
                .flatMap(Collection::stream)
                .distinct()
                .toList();
        }

        outboxWriter.enqueue(
            "LISTING_URGENT:" + listing.getId(),
            "NEW_SURPLUS_LISTING",
            userIds,
            "New surplus food available: " + listing.getTitle(),
            listing.getQuantity() + " " + listing.getUnit() + " in "
                + (listing.getPickupArea() != null ? listing.getPickupArea() : "your area")
                + " (expires " + listing.getExpiryAt() + ").",
            Map.of("listingId", listing.getId(), "category", listing.getCategory())
        );
    }

    public ListingDto toDto(FoodListingEntity listing) {
        return toDtoList(List.of(listing)).get(0);
    }

    private List<ListingDto> toDtoList(List<FoodListingEntity> listings) {
        if (listings.isEmpty()) {
            return List.of();
        }
        Set<Long> listingIds = listings.stream()
            .map(FoodListingEntity::getId)
            .collect(Collectors.toSet());
        Set<Long> donorOrgIds = listings.stream()
            .map(FoodListingEntity::getDonorOrgId)
            .collect(Collectors.toSet());

        Map<Long, String> orgNamesById = organizationRepository.findAllById(donorOrgIds).stream()
            .collect(Collectors.toMap(OrganizationEntity::getId, OrganizationEntity::getName));
        Map<Long, List<String>> allergenNamesByListing = allergenRepository.findByIdListingIdIn(listingIds).stream()
            .collect(Collectors.groupingBy(
                a -> a.getId().getListingId(),
                Collectors.mapping(a -> a.getId().getAllergen(), Collectors.toList())));
        Map<Long, List<ListingDto.ChangeRequestDto>> pendingChangesByListing = changeRequestRepository
            .findByListingIdInAndStatus(listingIds, ChangeRequestStatus.PENDING).stream()
            .collect(Collectors.groupingBy(
                ListingChangeRequestEntity::getListingId,
                Collectors.mapping(cr -> new ListingDto.ChangeRequestDto(
                    cr.getId(), cr.getListingId(), cr.getProposedByUserId(),
                    cr.getChangesJson(), cr.getStatus(), cr.getCreatedAt(), cr.getResolvedAt()),
                    Collectors.toList())));

        return listings.stream()
            .map(listing -> {
                String donorOrgName = orgNamesById.getOrDefault(
                    listing.getDonorOrgId(), "Donor #" + listing.getDonorOrgId());
                List<String> allergens = allergenNamesByListing
                    .getOrDefault(listing.getId(), List.of()).stream()
                    .sorted()
                    .toList();
                List<ListingDto.ChangeRequestDto> pendingChanges = pendingChangesByListing
                    .getOrDefault(listing.getId(), List.of());
                int urgencyScore = computeUrgencyScore(listing);
                String urgencyLevel = urgencyLevel(listing.getStatus(), urgencyScore);
                return new ListingDto(
                    listing.getId(),
                    listing.getDonorOrgId(),
                    donorOrgName,
                    listing.getTitle(),
                    listing.getCategory(),
                    listing.getQuantity(),
                    listing.getReservedQty(),
                    listing.getAvailableQty(),
                    listing.getUnit(),
                    listing.getPreparedAt(),
                    listing.getExpiryAt(),
                    listing.getStorageNotes(),
                    listing.getAllergenStatus(),
                    allergens,
                    listing.getStatus(),
                    listing.getPickupArea(),
                    listing.getPickupAddress(),
                    listing.getPhotoUrl(),
                    listing.getAttestedAt(),
                    listing.getAttestationVersion(),
                    listing.getVersion(),
                    urgencyScore,
                    urgencyLevel,
                    listing.getCreatedAt(),
                    listing.getUpdatedAt(),
                    listing.getPublishedAt(),
                    pendingChanges
                );
            })
            .toList();
    }

    private int computeUrgencyScore(FoodListingEntity listing) {
        if (listing.getStatus() == ListingStatus.EXPIRED || listing.getStatus() == ListingStatus.CANCELLED) {
            return 0;
        }
        long minutesLeft = Duration.between(clock.instant(), listing.getExpiryAt()).toMinutes();
        if (minutesLeft <= 0) {
            return 100;
        }
        if (minutesLeft <= 120) {
            return 95;
        }
        if (minutesLeft <= 360) {
            return 80;
        }
        if (minutesLeft <= 1440) {
            return 55;
        }
        return 25;
    }

    private String urgencyLevel(ListingStatus status, int score) {
        if (status == ListingStatus.EXPIRED) {
            return "EXPIRED";
        }
        if (status == ListingStatus.CANCELLED) {
            return "CANCELLED";
        }
        if (score >= 90) {
            return "CRITICAL";
        }
        if (score >= 75) {
            return "HIGH";
        }
        if (score >= 50) {
            return "MEDIUM";
        }
        return "NORMAL";
    }

    private List<String> normalizeAllergens(List<String> allergens) {
        if (allergens == null) {
            return List.of();
        }
        return allergens.stream()
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .distinct()
            .toList();
    }

    private String trimOrNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String serializeMap(Map<String, Object> map) {
        try {
            return objectMapper.writeValueAsString(map);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize change request", ex);
        }
    }

    private Map<String, Object> deserializeMap(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to parse change request", ex);
        }
    }
}

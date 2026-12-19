package com.foodbridge.reservation;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.auth.UserRole;
import com.foodbridge.common.api.ApiException;
import com.foodbridge.common.audit.DomainEventWriter;
import com.foodbridge.common.config.FoodBridgeProperties;
import com.foodbridge.listing.FoodListingEntity;
import com.foodbridge.listing.FoodListingRepository;
import com.foodbridge.listing.ListingStatus;
import com.foodbridge.notification.OutboxWriter;
import com.foodbridge.organization.OrganizationEntity;
import com.foodbridge.organization.OrganizationMemberRepository;
import com.foodbridge.organization.OrganizationPolicy;
import com.foodbridge.organization.OrganizationRepository;
import com.foodbridge.organization.OrganizationType;
import com.foodbridge.pickup.PickupEntity;
import com.foodbridge.pickup.PickupRepository;
import com.foodbridge.pickup.PickupStatus;
import com.foodbridge.reservation.dto.CreateReservationRequest;
import com.foodbridge.reservation.dto.ReservationDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReservationService {
    private final ReservationRepository reservationRepository;
    private final FoodListingRepository listingRepository;
    private final PickupRepository pickupRepository;
    private final IdempotencyKeyRepository idempotencyKeyRepository;
    private final OrganizationPolicy organizationPolicy;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final ConfirmationCodeService confirmationCodeService;
    private final DomainEventWriter domainEventWriter;
    private final OutboxWriter outboxWriter;
    private final FoodBridgeProperties properties;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Transactional
    public ReservationDto create(AuthenticatedUser user, Long listingId,
                                 CreateReservationRequest request, String idempotencyKey) {
        if (user.role() != UserRole.RECIPIENT) {
            throw ApiException.forbidden("RECIPIENT_REQUIRED", "Only recipients can reserve food listings");
        }
        OrganizationEntity recipientOrg = organizationPolicy.requireApprovedOrganization(
            user.userId(), OrganizationType.RECIPIENT_ORG);

        String trimmedKey = idempotencyKey == null ? null : idempotencyKey.trim();
        String payloadHash = null;
        if (trimmedKey != null && !trimmedKey.isEmpty()) {
            payloadHash = sha256Hex(listingId + ":" + request.requestedQty().stripTrailingZeros().toPlainString());
            Optional<IdempotencyKeyEntity> existingKey = idempotencyKeyRepository
                .findByUserIdAndIdempotencyKey(user.userId(), trimmedKey);
            if (existingKey.isPresent()) {
                IdempotencyKeyEntity stored = existingKey.get();
                if (!stored.getPayloadHash().equals(payloadHash)) {
                    throw ApiException.conflict("IDEMPOTENCY_CONFLICT",
                        "Idempotency-Key reused with a different request payload");
                }
                return deserializeDto(stored.getResponseBody());
            }
        }

        FoodListingEntity listing = listingRepository.findByIdForUpdate(listingId)
            .orElseThrow(() -> ApiException.notFound("Listing not found"));

        Instant now = clock.instant();
        if (listing.getStatus() != ListingStatus.AVAILABLE) {
            throw ApiException.conflict("LISTING_NOT_AVAILABLE",
                "Listing is not available for reservation (status: " + listing.getStatus() + ")");
        }
        if (!listing.getExpiryAt().isAfter(now)) {
            throw ApiException.unprocessable("LISTING_EXPIRED",
                "Listing pickup deadline has already passed");
        }
        if (listing.getAvailableQty().compareTo(request.requestedQty()) < 0) {
            throw ApiException.conflict("INSUFFICIENT_QUANTITY",
                "Requested quantity (" + request.requestedQty() + ") exceeds available quantity ("
                    + listing.getAvailableQty() + ")");
        }

        listing.setReservedQty(listing.getReservedQty().add(request.requestedQty()));
        listing.setUpdatedAt(now);
        listingRepository.save(listing);

        String rawCode = confirmationCodeService.generateCode();
        String codeHash = confirmationCodeService.hmacHex(rawCode);

        Instant holdCap = now.plus(properties.getWorkflow().getHoldWindowHours(), ChronoUnit.HOURS);
        Instant holdExpiresAt = holdCap.isBefore(listing.getExpiryAt()) ? holdCap : listing.getExpiryAt();

        ReservationEntity reservation = new ReservationEntity();
        reservation.setListingId(listing.getId());
        reservation.setRecipientOrgId(recipientOrg.getId());
        reservation.setCreatedByUserId(user.userId());
        reservation.setRequestedQty(request.requestedQty());
        reservation.setStatus(ReservationStatus.RESERVED);
        reservation.setHoldExpiresAt(holdExpiresAt);
        reservation.setConfirmationCodeHash(codeHash);
        reservation.setCreatedAt(now);
        reservation.setUpdatedAt(now);
        reservation = reservationRepository.save(reservation);

        domainEventWriter.record("RESERVATION", String.valueOf(reservation.getId()), user.userId(),
            null, ReservationStatus.RESERVED.name(),
            Map.of("listingId", listing.getId(), "requestedQty", reservation.getRequestedQty()));

        List<Long> donorUserIds = memberRepository.findByIdOrgId(listing.getDonorOrgId()).stream()
            .map(m -> m.getId().getUserId())
            .toList();
        outboxWriter.enqueue(
            "RESERVATION_CREATED:" + reservation.getId(),
            "RESERVATION_CREATED",
            donorUserIds,
            "New food reservation received",
            recipientOrg.getName() + " reserved " + reservation.getRequestedQty() + " " + listing.getUnit()
                + " of \"" + listing.getTitle() + "\".",
            Map.of("reservationId", reservation.getId(), "listingId", listing.getId())
        );

        ReservationDto dto = toDto(reservation, listing, null, rawCode);
        if (trimmedKey != null && !trimmedKey.isEmpty()) {
            IdempotencyKeyEntity keyEntity = new IdempotencyKeyEntity();
            keyEntity.setUserId(user.userId());
            keyEntity.setIdempotencyKey(trimmedKey);
            keyEntity.setPayloadHash(payloadHash);
            keyEntity.setResponseStatus(201);
            keyEntity.setResponseBody(serializeDto(dto));
            keyEntity.setCreatedAt(now);
            idempotencyKeyRepository.save(keyEntity);
        }
        return dto;
    }

    @Transactional(readOnly = true)
    public List<ReservationDto> list(AuthenticatedUser user) {
        List<ReservationEntity> reservations;
        if (user.role() == UserRole.ADMIN) {
            reservations = reservationRepository.findAllByOrderByCreatedAtDesc();
        } else if (user.role() == UserRole.RECIPIENT) {
            OrganizationEntity org = organizationPolicy.requireUserOrganization(
                user.userId(), OrganizationType.RECIPIENT_ORG);
            reservations = reservationRepository.findByRecipientOrgIdOrderByCreatedAtDesc(org.getId());
        } else if (user.role() == UserRole.DONOR) {
            OrganizationEntity org = organizationPolicy.requireUserOrganization(
                user.userId(), OrganizationType.DONOR_ORG);
            reservations = reservationRepository.findByDonorOrgId(org.getId());
        } else {
            throw ApiException.forbidden("ROLE_NOT_ALLOWED", "Volunteers view assigned pickups instead");
        }
        return toDtoList(reservations);
    }

    @Transactional(readOnly = true)
    public ReservationDto getById(AuthenticatedUser user, Long reservationId) {
        ReservationEntity reservation = reservationRepository.findById(reservationId)
            .orElseThrow(() -> ApiException.notFound("Reservation not found"));
        FoodListingEntity listing = listingRepository.findById(reservation.getListingId())
            .orElseThrow(() -> ApiException.notFound("Reservation not found"));
        ensureCanAccessReservation(user, reservation, listing);
        return toDto(reservation, listing, null, null);
    }

    @Transactional
    public ReservationDto cancel(AuthenticatedUser user, Long reservationId) {
        ReservationEntity reservation = reservationRepository.findById(reservationId)
            .orElseThrow(() -> ApiException.notFound("Reservation not found"));
        FoodListingEntity listing = listingRepository.findByIdForUpdate(reservation.getListingId())
            .orElseThrow(() -> ApiException.notFound("Reservation not found"));
        ensureCanAccessReservation(user, reservation, listing);

        if (reservation.getStatus() != ReservationStatus.RESERVED
            && reservation.getStatus() != ReservationStatus.PICKUP_CONFIRMED) {
            throw ApiException.conflict("CANNOT_CANCEL_RESERVATION",
                "Cannot cancel reservation in status " + reservation.getStatus());
        }

        Instant now = clock.instant();
        String from = reservation.getStatus().name();
        reservation.setStatus(ReservationStatus.CANCELLED);
        reservation.setUpdatedAt(now);
        reservationRepository.save(reservation);

        BigDecimal nextReserved = listing.getReservedQty().subtract(reservation.getRequestedQty());
        listing.setReservedQty(nextReserved.max(BigDecimal.ZERO));
        listing.setUpdatedAt(now);
        listingRepository.save(listing);

        PickupEntity pickup = pickupRepository.findByReservationId(reservationId).orElse(null);
        if (pickup != null && (pickup.getStatus() == PickupStatus.PROPOSED
            || pickup.getStatus() == PickupStatus.CONFIRMED)) {
            String pickupFrom = pickup.getStatus().name();
            pickup.setStatus(PickupStatus.CANCELLED);
            pickup.setUpdatedAt(now);
            pickupRepository.save(pickup);
            domainEventWriter.record("PICKUP", String.valueOf(pickup.getId()), user.userId(),
                pickupFrom, PickupStatus.CANCELLED.name(), Map.of("reason", "RESERVATION_CANCELLED"));
        }

        domainEventWriter.record("RESERVATION", String.valueOf(reservation.getId()), user.userId(),
            from, ReservationStatus.CANCELLED.name(), Map.of());

        List<Long> notifyUsers = user.role() == UserRole.RECIPIENT
            ? memberRepository.findByIdOrgId(listing.getDonorOrgId()).stream().map(m -> m.getId().getUserId()).toList()
            : memberRepository.findByIdOrgId(reservation.getRecipientOrgId()).stream().map(m -> m.getId().getUserId()).toList();
        outboxWriter.enqueue(
            "RESERVATION_CANCELLED:" + reservation.getId(),
            "RESERVATION_CANCELLED",
            notifyUsers,
            "Reservation cancelled",
            "Reservation #" + reservation.getId() + " for \"" + listing.getTitle() + "\" was cancelled.",
            Map.of("reservationId", reservation.getId(), "listingId", listing.getId())
        );

        return toDto(reservation, listing, pickup, null);
    }

    public void ensureCanAccessReservation(AuthenticatedUser user, ReservationEntity reservation,
                                           FoodListingEntity listing) {
        if (user.role() == UserRole.ADMIN) {
            return;
        }
        if (user.role() == UserRole.RECIPIENT
            && memberRepository.existsByIdOrgIdAndIdUserId(reservation.getRecipientOrgId(), user.userId())) {
            return;
        }
        if (user.role() == UserRole.DONOR
            && memberRepository.existsByIdOrgIdAndIdUserId(listing.getDonorOrgId(), user.userId())) {
            return;
        }
        throw ApiException.notFound("Reservation not found");
    }

    public ReservationDto toDto(ReservationEntity reservation, FoodListingEntity listingInput,
                                PickupEntity pickupInput, String plaintextCode) {
        FoodListingEntity listing = listingInput != null ? listingInput
            : listingRepository.findById(reservation.getListingId()).orElse(null);
        PickupEntity pickup = pickupInput != null ? pickupInput
            : pickupRepository.findByReservationId(reservation.getId()).orElse(null);

        String donorOrgName = listing == null ? null : organizationRepository.findById(listing.getDonorOrgId())
            .map(OrganizationEntity::getName).orElse(null);
        String recipientOrgName = organizationRepository.findById(reservation.getRecipientOrgId())
            .map(OrganizationEntity::getName).orElse(null);

        return buildDto(reservation, listing, pickup, plaintextCode, donorOrgName, recipientOrgName);
    }

    private List<ReservationDto> toDtoList(List<ReservationEntity> reservations) {
        if (reservations.isEmpty()) {
            return List.of();
        }
        Set<Long> listingIds = reservations.stream()
            .map(ReservationEntity::getListingId)
            .collect(Collectors.toSet());
        Set<Long> reservationIds = reservations.stream()
            .map(ReservationEntity::getId)
            .collect(Collectors.toSet());

        Map<Long, FoodListingEntity> listingsById = listingRepository.findAllById(listingIds).stream()
            .collect(Collectors.toMap(FoodListingEntity::getId, Function.identity()));
        Map<Long, PickupEntity> pickupsByReservationId = pickupRepository.findByReservationIdIn(reservationIds).stream()
            .collect(Collectors.toMap(PickupEntity::getReservationId, Function.identity(), (a, b) -> a));

        Set<Long> orgIds = reservations.stream()
            .map(ReservationEntity::getRecipientOrgId)
            .collect(Collectors.toSet());
        listingsById.values().stream()
            .map(FoodListingEntity::getDonorOrgId)
            .filter(Objects::nonNull)
            .forEach(orgIds::add);
        Map<Long, String> orgNamesById = organizationRepository.findAllById(orgIds).stream()
            .collect(Collectors.toMap(OrganizationEntity::getId, OrganizationEntity::getName));

        return reservations.stream()
            .map(reservation -> {
                FoodListingEntity listing = listingsById.get(reservation.getListingId());
                PickupEntity pickup = pickupsByReservationId.get(reservation.getId());
                String donorOrgName = listing == null ? null : orgNamesById.get(listing.getDonorOrgId());
                String recipientOrgName = orgNamesById.get(reservation.getRecipientOrgId());
                return buildDto(reservation, listing, pickup, null, donorOrgName, recipientOrgName);
            })
            .toList();
    }

    private ReservationDto buildDto(ReservationEntity reservation, FoodListingEntity listing, PickupEntity pickup,
                                    String plaintextCode, String donorOrgName, String recipientOrgName) {
        return new ReservationDto(
            reservation.getId(),
            reservation.getListingId(),
            listing != null ? listing.getTitle() : null,
            listing != null ? listing.getUnit() : null,
            listing != null ? listing.getDonorOrgId() : null,
            donorOrgName,
            reservation.getRecipientOrgId(),
            recipientOrgName,
            reservation.getRequestedQty(),
            reservation.getVerifiedQty(),
            reservation.getStatus(),
            reservation.getHoldExpiresAt(),
            plaintextCode,
            pickup != null ? pickup.getId() : null,
            pickup != null ? pickup.getStatus() : null,
            pickup != null ? pickup.getScheduledAt() : null,
            reservation.getVerifiedAt(),
            reservation.getCreatedAt(),
            reservation.getUpdatedAt()
        );
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    private String serializeDto(ReservationDto dto) {
        try {
            return objectMapper.writeValueAsString(dto);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize reservation response", ex);
        }
    }

    private ReservationDto deserializeDto(String json) {
        try {
            return objectMapper.readValue(json, ReservationDto.class);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to deserialize cached reservation response", ex);
        }
    }
}

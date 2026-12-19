package com.foodbridge.pickup;

import java.time.Clock;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.auth.UserEntity;
import com.foodbridge.auth.UserRepository;
import com.foodbridge.auth.UserRole;
import com.foodbridge.auth.UserStatus;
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
import com.foodbridge.pickup.dto.AssignVolunteerRequest;
import com.foodbridge.pickup.dto.ConfirmCollectionRequest;
import com.foodbridge.pickup.dto.PickupDto;
import com.foodbridge.pickup.dto.PickupSlotRequest;
import com.foodbridge.pickup.dto.VolunteerDto;
import com.foodbridge.reservation.ReservationEntity;
import com.foodbridge.reservation.ReservationRepository;
import com.foodbridge.reservation.ReservationService;
import com.foodbridge.reservation.ReservationStatus;
import com.foodbridge.verification.DonationVerificationEntity;
import com.foodbridge.verification.DonationVerificationRepository;
import com.foodbridge.verification.VerificationPartyStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PickupService {
    private final PickupRepository pickupRepository;
    private final ReservationRepository reservationRepository;
    private final FoodListingRepository listingRepository;
    private final DonationVerificationRepository verificationRepository;
    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final OrganizationPolicy organizationPolicy;
    private final ReservationService reservationService;
    private final DomainEventWriter domainEventWriter;
    private final OutboxWriter outboxWriter;
    private final Clock clock;

    @Transactional
    public PickupDto negotiateSlot(AuthenticatedUser user, Long reservationId, PickupSlotRequest request) {
        if (user.role() != UserRole.DONOR && user.role() != UserRole.RECIPIENT) {
            throw ApiException.forbidden("PARTY_REQUIRED",
                "Only donor or recipient organization members can schedule pickup slots");
        }
        ReservationEntity reservation = reservationRepository.findById(reservationId)
            .orElseThrow(() -> ApiException.notFound("Reservation not found"));
        FoodListingEntity listing = listingRepository.findById(reservation.getListingId())
            .orElseThrow(() -> ApiException.notFound("Reservation not found"));
        reservationService.ensureCanAccessReservation(user, reservation, listing);

        if (reservation.getStatus() != ReservationStatus.RESERVED
            && reservation.getStatus() != ReservationStatus.PICKUP_CONFIRMED) {
            throw ApiException.conflict("INVALID_RESERVATION_STATE",
                "Cannot schedule pickup for reservation in status " + reservation.getStatus());
        }

        String callerParty = user.role() == UserRole.DONOR ? "DONOR" : "RECIPIENT";
        Instant now = clock.instant();
        PickupEntity pickup = pickupRepository.findByReservationId(reservationId).orElse(null);

        boolean shouldConfirm;
        if (request.action() == PickupSlotRequest.SlotAction.CONFIRM) {
            shouldConfirm = true;
        } else if (request.action() == PickupSlotRequest.SlotAction.PROPOSE) {
            shouldConfirm = false;
        } else {
            shouldConfirm = pickup != null
                && pickup.getStatus() == PickupStatus.PROPOSED
                && !callerParty.equals(pickup.getProposedBy())
                && (request.scheduledAt() == null || Objects.equals(request.scheduledAt(), pickup.getScheduledAt()));
        }

        if (shouldConfirm) {
            if (pickup == null || pickup.getScheduledAt() == null) {
                throw ApiException.unprocessable("NO_SLOT_TO_CONFIRM",
                    "A pickup slot must be proposed before confirming");
            }
            if (pickup.getStatus() == PickupStatus.CONFIRMED) {
                return toDto(pickup, reservation, listing);
            }
            if (callerParty.equals(pickup.getProposedBy())) {
                throw ApiException.conflict("CANNOT_SELF_CONFIRM",
                    "The other party must confirm the proposed pickup slot");
            }
            String fromPickup = pickup.getStatus().name();
            String fromRes = reservation.getStatus().name();
            pickup.setStatus(PickupStatus.CONFIRMED);
            if (request.notes() != null && !request.notes().isBlank()) {
                pickup.setSlotNotes(request.notes().trim());
            }
            if (request.volunteerId() != null) {
                assignVolunteerInternal(pickup, request.volunteerId());
            }
            pickup.setUpdatedAt(now);
            pickup = pickupRepository.save(pickup);

            reservation.setStatus(ReservationStatus.PICKUP_CONFIRMED);
            reservation.setUpdatedAt(now);
            reservationRepository.save(reservation);

            domainEventWriter.record("PICKUP", String.valueOf(pickup.getId()), user.userId(),
                fromPickup, PickupStatus.CONFIRMED.name(), Map.of("scheduledAt", pickup.getScheduledAt()));
            domainEventWriter.record("RESERVATION", String.valueOf(reservation.getId()), user.userId(),
                fromRes, ReservationStatus.PICKUP_CONFIRMED.name(), Map.of("pickupId", pickup.getId()));

            notifyOtherParty(listing, reservation, user.role(),
                "PICKUP_CONFIRMED:" + pickup.getId() + ":" + pickup.getVersion(),
                "PICKUP_CONFIRMED",
                "Pickup slot confirmed",
                "Pickup for \"" + listing.getTitle() + "\" confirmed for " + pickup.getScheduledAt(),
                pickup.getId());
            return toDto(pickup, reservation, listing);
        }

        if (request.scheduledAt() == null) {
            throw ApiException.badRequest("SCHEDULED_AT_REQUIRED",
                "scheduledAt is required when proposing a pickup slot");
        }
        if (!request.scheduledAt().isAfter(now)) {
            throw ApiException.unprocessable("INVALID_PICKUP_SLOT",
                "Pickup slot must be in the future");
        }
        if (request.scheduledAt().isAfter(listing.getExpiryAt())) {
            throw ApiException.unprocessable("SLOT_AFTER_EXPIRY",
                "Pickup slot cannot be after the listing expiry deadline (" + listing.getExpiryAt() + ")");
        }

        if (pickup == null) {
            pickup = new PickupEntity();
            pickup.setReservationId(reservationId);
            pickup.setCreatedAt(now);
        }
        String fromStatus = pickup.getStatus() != null ? pickup.getStatus().name() : null;
        pickup.setScheduledAt(request.scheduledAt());
        pickup.setProposedBy(callerParty);
        pickup.setSlotNotes(request.notes() != null && !request.notes().isBlank() ? request.notes().trim() : null);
        pickup.setStatus(PickupStatus.PROPOSED);
        if (request.volunteerId() != null) {
            assignVolunteerInternal(pickup, request.volunteerId());
        }
        pickup.setUpdatedAt(now);
        pickup = pickupRepository.save(pickup);

        if (reservation.getStatus() == ReservationStatus.PICKUP_CONFIRMED) {
            reservation.setStatus(ReservationStatus.RESERVED);
            reservation.setUpdatedAt(now);
            reservationRepository.save(reservation);
        }

        domainEventWriter.record("PICKUP", String.valueOf(pickup.getId()), user.userId(),
            fromStatus, PickupStatus.PROPOSED.name(),
            Map.of("scheduledAt", pickup.getScheduledAt(), "proposedBy", callerParty));

        notifyOtherParty(listing, reservation, user.role(),
            "PICKUP_PROPOSED:" + pickup.getId() + ":" + pickup.getScheduledAt().toEpochMilli(),
            "PICKUP_SLOT_PROPOSED",
            "Pickup slot proposed",
            callerParty + " proposed pickup for \"" + listing.getTitle() + "\" at " + pickup.getScheduledAt(),
            pickup.getId());

        return toDto(pickup, reservation, listing);
    }

    @Transactional
    public PickupDto assignVolunteer(AuthenticatedUser user, Long pickupId, AssignVolunteerRequest request) {
        if (user.role() == UserRole.VOLUNTEER) {
            throw ApiException.forbidden("VOLUNTEER_CANNOT_ASSIGN",
                "Volunteers cannot reassign pickups");
        }
        PickupEntity pickup = pickupRepository.findById(pickupId)
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        ReservationEntity reservation = reservationRepository.findById(pickup.getReservationId())
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        FoodListingEntity listing = listingRepository.findById(reservation.getListingId())
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        reservationService.ensureCanAccessReservation(user, reservation, listing);

        if (pickup.getStatus() == PickupStatus.COLLECTED || pickup.getStatus() == PickupStatus.CANCELLED) {
            throw ApiException.conflict("PICKUP_TERMINAL",
                "Cannot assign volunteer to pickup in status " + pickup.getStatus());
        }

        assignVolunteerInternal(pickup, request.volunteerId());
        pickup.setUpdatedAt(clock.instant());
        pickup = pickupRepository.save(pickup);

        outboxWriter.enqueue(
            "VOLUNTEER_ASSIGNED:" + pickup.getId() + ":" + request.volunteerId(),
            "VOLUNTEER_ASSIGNED",
            List.of(request.volunteerId()),
            "New pickup assigned",
            "You have been assigned pickup #" + pickup.getId() + " for \"" + listing.getTitle() + "\".",
            Map.of("pickupId", pickup.getId(), "reservationId", reservation.getId())
        );
        domainEventWriter.record("PICKUP", String.valueOf(pickup.getId()), user.userId(),
            pickup.getStatus().name(), pickup.getStatus().name(),
            Map.of("volunteerId", request.volunteerId()));

        return toDto(pickup, reservation, listing);
    }

    @Transactional(readOnly = true)
    public List<PickupDto> list(AuthenticatedUser user) {
        List<PickupEntity> pickups;
        if (user.role() == UserRole.ADMIN) {
            pickups = pickupRepository.findAllByOrderByCreatedAtDesc();
        } else if (user.role() == UserRole.VOLUNTEER) {
            pickups = pickupRepository.findByVolunteerIdOrderByScheduledAtAsc(user.userId());
        } else if (user.role() == UserRole.RECIPIENT) {
            OrganizationEntity org = organizationPolicy.requireUserOrganization(
                user.userId(), OrganizationType.RECIPIENT_ORG);
            pickups = pickupRepository.findByRecipientOrgId(org.getId());
        } else {
            OrganizationEntity org = organizationPolicy.requireUserOrganization(
                user.userId(), OrganizationType.DONOR_ORG);
            pickups = pickupRepository.findByDonorOrgId(org.getId());
        }
        return toDtoList(pickups);
    }

    @Transactional(readOnly = true)
    public PickupDto getById(AuthenticatedUser user, Long pickupId) {
        PickupEntity pickup = pickupRepository.findById(pickupId)
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        ReservationEntity reservation = reservationRepository.findById(pickup.getReservationId())
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        FoodListingEntity listing = listingRepository.findById(reservation.getListingId())
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        ensureCanAccessPickup(user, pickup, reservation, listing);
        return toDto(pickup, reservation, listing);
    }

    @Transactional
    public PickupDto acceptAssignment(AuthenticatedUser user, Long pickupId) {
        if (user.role() != UserRole.VOLUNTEER) {
            throw ApiException.forbidden("VOLUNTEER_REQUIRED", "Only volunteers can accept pickup assignments");
        }
        PickupEntity pickup = pickupRepository.findById(pickupId)
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        if (!Objects.equals(pickup.getVolunteerId(), user.userId())) {
            throw ApiException.notFound("Pickup not found");
        }
        domainEventWriter.record("PICKUP", String.valueOf(pickup.getId()), user.userId(),
            pickup.getStatus().name(), pickup.getStatus().name(), Map.of("volunteerAccepted", true));
        return toDto(pickup, null, null);
    }

    @Transactional
    public PickupDto confirmCollection(AuthenticatedUser user, Long pickupId, ConfirmCollectionRequest request) {
        PickupEntity pickup = pickupRepository.findById(pickupId)
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        ReservationEntity reservation = reservationRepository.findById(pickup.getReservationId())
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        FoodListingEntity listing = listingRepository.findById(reservation.getListingId())
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        ensureCanAccessPickup(user, pickup, reservation, listing);

        if (pickup.getStatus() != PickupStatus.CONFIRMED) {
            throw ApiException.conflict("PICKUP_NOT_CONFIRMED",
                "Pickup must be CONFIRMED before recording collection (current: " + pickup.getStatus() + ")");
        }

        Instant now = clock.instant();
        pickup.setStatus(PickupStatus.COLLECTED);
        pickup.setCollectedAt(now);
        if (request != null && request.notes() != null && !request.notes().isBlank()) {
            pickup.setSlotNotes(request.notes().trim());
        }
        pickup.setUpdatedAt(now);
        pickup = pickupRepository.save(pickup);

        reservation.setStatus(ReservationStatus.COLLECTED);
        reservation.setUpdatedAt(now);
        reservationRepository.save(reservation);

        DonationVerificationEntity verification = verificationRepository.findByPickupId(pickup.getId())
            .orElseGet(() -> {
                DonationVerificationEntity v = new DonationVerificationEntity();
                v.setPickupId(pickupId);
                v.setVerificationStatus(VerificationPartyStatus.AWAITING_BOTH);
                v.setConfirmedCodeHash(reservation.getConfirmationCodeHash());
                v.setVerificationAttempts(0);
                v.setCreatedAt(now);
                v.setUpdatedAt(now);
                return verificationRepository.save(v);
            });

        domainEventWriter.record("PICKUP", String.valueOf(pickup.getId()), user.userId(),
            PickupStatus.CONFIRMED.name(), PickupStatus.COLLECTED.name(),
            Map.of("verificationId", verification.getId()));
        domainEventWriter.record("RESERVATION", String.valueOf(reservation.getId()), user.userId(),
            ReservationStatus.PICKUP_CONFIRMED.name(), ReservationStatus.COLLECTED.name(), Map.of());

        List<Long> partyUsers = new java.util.ArrayList<>();
        memberRepository.findByIdOrgId(listing.getDonorOrgId()).forEach(m -> partyUsers.add(m.getId().getUserId()));
        memberRepository.findByIdOrgId(reservation.getRecipientOrgId()).forEach(m -> partyUsers.add(m.getId().getUserId()));
        outboxWriter.enqueue(
            "PICKUP_COLLECTED:" + pickup.getId(),
            "PICKUP_COLLECTED",
            partyUsers,
            "Pickup collected — verify handover quantities",
            "Pickup #" + pickup.getId() + " for \"" + listing.getTitle()
                + "\" was collected. Both parties must confirm handover quantities.",
            Map.of("pickupId", pickup.getId(), "reservationId", reservation.getId())
        );

        return toDto(pickup, reservation, listing);
    }

    @Transactional(readOnly = true)
    public List<VolunteerDto> listVolunteers() {
        return userRepository.findByRoleAndStatusOrderByNameAsc(UserRole.VOLUNTEER, UserStatus.ACTIVE)
            .stream()
            .map(u -> new VolunteerDto(u.getId(), u.getName(), u.getEmail()))
            .toList();
    }

    public void ensureCanAccessPickup(AuthenticatedUser user, PickupEntity pickup,
                                      ReservationEntity reservation, FoodListingEntity listing) {
        if (user.role() == UserRole.ADMIN) {
            return;
        }
        if (user.role() == UserRole.VOLUNTEER) {
            if (!Objects.equals(pickup.getVolunteerId(), user.userId())) {
                throw ApiException.notFound("Pickup not found");
            }
            return;
        }
        reservationService.ensureCanAccessReservation(user, reservation, listing);
    }

    private void assignVolunteerInternal(PickupEntity pickup, Long volunteerId) {
        UserEntity volunteer = userRepository.findById(volunteerId)
            .orElseThrow(() -> ApiException.notFound("Volunteer not found"));
        if (volunteer.getRole() != UserRole.VOLUNTEER || volunteer.getStatus() != UserStatus.ACTIVE) {
            throw ApiException.unprocessable("INVALID_VOLUNTEER",
                "Target user is not an active volunteer");
        }
        pickup.setVolunteerId(volunteerId);
    }

    private void notifyOtherParty(FoodListingEntity listing, ReservationEntity reservation,
                                  UserRole actorRole, String dedupeKey, String type,
                                  String title, String message, Long pickupId) {
        Long targetOrgId = actorRole == UserRole.DONOR
            ? reservation.getRecipientOrgId() : listing.getDonorOrgId();
        List<Long> userIds = memberRepository.findByIdOrgId(targetOrgId).stream()
            .map(m -> m.getId().getUserId())
            .toList();
        outboxWriter.enqueue(dedupeKey, type, userIds, title, message,
            Map.of("pickupId", pickupId, "reservationId", reservation.getId()));
    }

    public PickupDto toDto(PickupEntity pickup, ReservationEntity resInput, FoodListingEntity listingInput) {
        ReservationEntity reservation = resInput != null ? resInput
            : reservationRepository.findById(pickup.getReservationId()).orElse(null);
        FoodListingEntity listing = listingInput != null ? listingInput
            : (reservation != null ? listingRepository.findById(reservation.getListingId()).orElse(null) : null);

        String donorOrgName = listing == null ? null : organizationRepository.findById(listing.getDonorOrgId())
            .map(OrganizationEntity::getName).orElse(null);
        String recipientOrgName = reservation == null ? null
            : organizationRepository.findById(reservation.getRecipientOrgId())
                .map(OrganizationEntity::getName).orElse(null);
        String volunteerName = pickup.getVolunteerId() == null ? null
            : userRepository.findById(pickup.getVolunteerId()).map(UserEntity::getName).orElse(null);
        VerificationPartyStatus verificationStatus = verificationRepository.findByPickupId(pickup.getId())
            .map(DonationVerificationEntity::getVerificationStatus)
            .orElse(null);

        return buildDto(pickup, reservation, listing, donorOrgName, recipientOrgName,
            volunteerName, verificationStatus);
    }

    private List<PickupDto> toDtoList(List<PickupEntity> pickups) {
        if (pickups.isEmpty()) {
            return List.of();
        }
        Set<Long> reservationIds = pickups.stream()
            .map(PickupEntity::getReservationId)
            .collect(Collectors.toSet());
        Map<Long, ReservationEntity> reservationsById = reservationRepository.findAllById(reservationIds).stream()
            .collect(Collectors.toMap(ReservationEntity::getId, Function.identity()));

        Set<Long> listingIds = reservationsById.values().stream()
            .map(ReservationEntity::getListingId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
        Map<Long, FoodListingEntity> listingsById = listingRepository.findAllById(listingIds).stream()
            .collect(Collectors.toMap(FoodListingEntity::getId, Function.identity()));

        Set<Long> orgIds = new HashSet<>();
        reservationsById.values().forEach(r -> orgIds.add(r.getRecipientOrgId()));
        listingsById.values().forEach(l -> orgIds.add(l.getDonorOrgId()));
        Map<Long, String> orgNamesById = organizationRepository.findAllById(orgIds).stream()
            .collect(Collectors.toMap(OrganizationEntity::getId, OrganizationEntity::getName));

        Set<Long> volunteerIds = pickups.stream()
            .map(PickupEntity::getVolunteerId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
        Map<Long, String> volunteerNamesById = userRepository.findAllById(volunteerIds).stream()
            .collect(Collectors.toMap(UserEntity::getId, UserEntity::getName));

        Set<Long> pickupIds = pickups.stream()
            .map(PickupEntity::getId)
            .collect(Collectors.toSet());
        Map<Long, VerificationPartyStatus> verificationStatusByPickup = verificationRepository
            .findByPickupIdIn(pickupIds).stream()
            .collect(Collectors.toMap(DonationVerificationEntity::getPickupId,
                DonationVerificationEntity::getVerificationStatus, (a, b) -> a));

        return pickups.stream()
            .map(pickup -> {
                ReservationEntity reservation = reservationsById.get(pickup.getReservationId());
                FoodListingEntity listing = reservation == null ? null
                    : listingsById.get(reservation.getListingId());
                String donorOrgName = listing == null ? null : orgNamesById.get(listing.getDonorOrgId());
                String recipientOrgName = reservation == null ? null
                    : orgNamesById.get(reservation.getRecipientOrgId());
                String volunteerName = pickup.getVolunteerId() == null ? null
                    : volunteerNamesById.get(pickup.getVolunteerId());
                return buildDto(pickup, reservation, listing, donorOrgName, recipientOrgName,
                    volunteerName, verificationStatusByPickup.get(pickup.getId()));
            })
            .toList();
    }

    private PickupDto buildDto(PickupEntity pickup, ReservationEntity reservation, FoodListingEntity listing,
                               String donorOrgName, String recipientOrgName, String volunteerName,
                               VerificationPartyStatus verificationStatus) {
        return new PickupDto(
            pickup.getId(),
            pickup.getReservationId(),
            listing != null ? listing.getId() : null,
            listing != null ? listing.getTitle() : null,
            reservation != null ? reservation.getRequestedQty() : null,
            listing != null ? listing.getUnit() : null,
            listing != null ? listing.getPickupArea() : null,
            listing != null ? listing.getPickupAddress() : null,
            listing != null ? listing.getDonorOrgId() : null,
            donorOrgName,
            reservation != null ? reservation.getRecipientOrgId() : null,
            recipientOrgName,
            pickup.getVolunteerId(),
            volunteerName,
            pickup.getScheduledAt(),
            pickup.getProposedBy(),
            pickup.getSlotNotes(),
            pickup.getCollectedAt(),
            pickup.getStatus(),
            reservation != null ? reservation.getStatus() : null,
            verificationStatus,
            pickup.getVersion(),
            pickup.getCreatedAt(),
            pickup.getUpdatedAt()
        );
    }
}

package com.foodbridge.pickup;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.auth.UserEntity;
import com.foodbridge.auth.UserRepository;
import com.foodbridge.auth.UserRole;
import com.foodbridge.auth.UserStatus;
import com.foodbridge.common.api.ApiException;
import com.foodbridge.common.audit.DomainEventWriter;
import com.foodbridge.feasibility.FeasibilityStatus;
import com.foodbridge.feasibility.RescueFeasibilityService;
import com.foodbridge.listing.FoodListingEntity;
import com.foodbridge.listing.FoodListingRepository;
import com.foodbridge.notification.OutboxWriter;
import com.foodbridge.organization.OrganizationMemberRepository;
import com.foodbridge.pickup.dto.PickupDto;
import com.foodbridge.reservation.ReservationEntity;
import com.foodbridge.reservation.ReservationRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pickups")
@RequiredArgsConstructor
public class BackupRescueController {
    private final PickupRepository pickupRepository;
    private final PickupAssignmentHistoryRepository historyRepository;
    private final CustodyTransferRepository custodyTransferRepository;
    private final ReservationRepository reservationRepository;
    private final FoodListingRepository listingRepository;
    private final UserRepository userRepository;
    private final OrganizationMemberRepository memberRepository;
    private final RescueFeasibilityService feasibilityService;
    private final PickupService pickupService;
    private final DomainEventWriter domainEventWriter;
    private final OutboxWriter outboxWriter;
    private final Clock clock;

    @GetMapping("/backup-opportunities")
    @PreAuthorize("hasRole('VOLUNTEER')")
    @Transactional(readOnly = true)
    public ResponseEntity<List<PickupDto>> listBackupOpportunities() {
        List<PickupEntity> list = pickupRepository.findByNeedsBackupTrueAndStatusInOrderByScheduledAtAsc(
            List.of(PickupStatus.CONFIRMED, PickupStatus.PROPOSED));
        return ResponseEntity.ok(list.stream().map(p -> pickupService.toDto(p, null, null)).toList());
    }

    @PostMapping("/{id}/cancel-assignment")
    @PreAuthorize("hasRole('VOLUNTEER')")
    @Transactional
    public ResponseEntity<PickupDto> cancelAssignment(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id,
        @Valid @RequestBody(required = false) CancelAssignmentRequest req) {
        PickupEntity pickup = pickupRepository.findByIdForUpdate(id)
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        if (!Objects.equals(pickup.getVolunteerId(), user.userId())) {
            throw ApiException.notFound("Pickup not found");
        }
        if (pickup.getStatus() == PickupStatus.COLLECTED) {
            throw ApiException.conflict("ALREADY_COLLECTED",
                "Cannot cancel assignment after food has been collected; record an authorized custody transfer instead");
        }

        ReservationEntity res = reservationRepository.findById(pickup.getReservationId())
            .orElseThrow(() -> ApiException.notFound("Reservation not found"));
        FoodListingEntity listing = listingRepository.findById(res.getListingId())
            .orElseThrow(() -> ApiException.notFound("Listing not found"));

        Instant now = clock.instant();
        String reason = req != null && req.reason() != null ? req.reason().trim() : "Cancelled by assigned volunteer";

        PickupAssignmentHistoryEntity hist = new PickupAssignmentHistoryEntity();
        hist.setPickupId(pickup.getId());
        hist.setVolunteerId(user.userId());
        hist.setAction("CANCELLED_BY_VOLUNTEER");
        hist.setReason(reason);
        hist.setOccurredAt(now);
        historyRepository.save(hist);

        pickup.setVolunteerId(null);
        pickup.setNeedsBackup(true);
        pickup.setUpdatedAt(now);
        pickup = pickupRepository.save(pickup);

        RescueFeasibilityService.FeasibilityResult feas = feasibilityService.evaluate(
            new RescueFeasibilityService.FeasibilityRequest(
                listing.getId(), res.getRecipientOrgId(), listing.getExpiryAt(),
                now, null, null, null, null, null, false));

        if (feas.status() == FeasibilityStatus.INFEASIBLE) {
            List<Long> partyUsers = new ArrayList<>();
            memberRepository.findByIdOrgId(listing.getDonorOrgId()).forEach(m -> partyUsers.add(m.getId().getUserId()));
            memberRepository.findByIdOrgId(res.getRecipientOrgId()).forEach(m -> partyUsers.add(m.getId().getUserId()));
            outboxWriter.enqueue(
                "BACKUP_INFEASIBLE:" + pickup.getId() + ":" + now.toEpochMilli(),
                "RESCUE_INFEASIBLE_ALERT",
                partyUsers,
                "Pickup rescue at risk / infeasible",
                "Volunteer cancelled pickup #" + pickup.getId() + " and remaining time is infeasible.",
                Map.of("pickupId", pickup.getId())
            );
        } else {
            List<Long> backupVols = userRepository.findByRoleAndStatusOrderByNameAsc(
                    UserRole.VOLUNTEER, UserStatus.ACTIVE).stream()
                .map(UserEntity::getId)
                .filter(vid -> !vid.equals(user.userId()))
                .toList();
            outboxWriter.enqueue(
                "BACKUP_NEEDED:" + pickup.getId() + ":" + now.toEpochMilli(),
                "BACKUP_VOLUNTEER_NEEDED",
                backupVols,
                "Backup volunteer needed for pickup #" + pickup.getId(),
                "\"" + listing.getTitle() + "\" needs a backup driver in " + listing.getPickupArea(),
                Map.of("pickupId", pickup.getId())
            );
        }

        domainEventWriter.record("PICKUP", String.valueOf(pickup.getId()), user.userId(),
            pickup.getStatus().name(), pickup.getStatus().name(),
            Map.of("needsBackup", true, "reason", reason));

        return ResponseEntity.ok(pickupService.toDto(pickup, res, listing));
    }

    @PostMapping("/{id}/claim-backup")
    @PreAuthorize("hasRole('VOLUNTEER')")
    @Transactional
    public ResponseEntity<PickupDto> claimBackup(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id) {
        PickupEntity pickup = pickupRepository.findByIdForUpdate(id)
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        if (pickup.getStatus() == PickupStatus.COLLECTED || pickup.getStatus() == PickupStatus.CANCELLED) {
            throw ApiException.conflict("PICKUP_TERMINAL", "Pickup cannot be claimed in status " + pickup.getStatus());
        }
        if (!pickup.isNeedsBackup() && pickup.getVolunteerId() != null) {
            throw ApiException.conflict("ALREADY_ASSIGNED",
                "Pickup is already assigned to another volunteer");
        }

        Instant now = clock.instant();
        pickup.setVolunteerId(user.userId());
        pickup.setNeedsBackup(false);
        pickup.setUpdatedAt(now);
        pickup = pickupRepository.save(pickup);

        PickupAssignmentHistoryEntity hist = new PickupAssignmentHistoryEntity();
        hist.setPickupId(pickup.getId());
        hist.setVolunteerId(user.userId());
        hist.setAction("BACKUP_ACCEPTED");
        hist.setReason("Claimed from backup rescue queue");
        hist.setOccurredAt(now);
        historyRepository.save(hist);

        ReservationEntity res = reservationRepository.findById(pickup.getReservationId()).orElseThrow();
        FoodListingEntity listing = listingRepository.findById(res.getListingId()).orElseThrow();
        List<Long> partyUsers = new ArrayList<>();
        memberRepository.findByIdOrgId(listing.getDonorOrgId()).forEach(m -> partyUsers.add(m.getId().getUserId()));
        memberRepository.findByIdOrgId(res.getRecipientOrgId()).forEach(m -> partyUsers.add(m.getId().getUserId()));
        outboxWriter.enqueue(
            "BACKUP_CLAIMED:" + pickup.getId() + ":" + user.userId(),
            "BACKUP_VOLUNTEER_ASSIGNED",
            partyUsers,
            "Backup volunteer assigned",
            "Backup volunteer claimed pickup #" + pickup.getId() + " for \"" + listing.getTitle() + "\".",
            Map.of("pickupId", pickup.getId(), "volunteerId", user.userId())
        );

        return ResponseEntity.ok(pickupService.toDto(pickup, res, listing));
    }

    @PostMapping("/{id}/custody-transfer")
    @PreAuthorize("hasAnyRole('DONOR','RECIPIENT','VOLUNTEER')")
    @Transactional
    public ResponseEntity<CustodyTransferEntity> transferCustody(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id,
        @Valid @RequestBody CustodyTransferRequest req) {
        PickupEntity pickup = pickupRepository.findByIdForUpdate(id)
            .orElseThrow(() -> ApiException.notFound("Pickup not found"));
        ReservationEntity res = reservationRepository.findById(pickup.getReservationId()).orElseThrow();
        FoodListingEntity listing = listingRepository.findById(res.getListingId()).orElseThrow();
        pickupService.ensureCanAccessPickup(user, pickup, res, listing);

        if (pickup.getStatus() != PickupStatus.COLLECTED) {
            throw ApiException.conflict("NOT_COLLECTED", "Custody transfer applies to collected pickups");
        }
        UserEntity target = userRepository.findById(req.toVolunteerUserId())
            .filter(u -> u.getRole() == UserRole.VOLUNTEER && u.getStatus() == UserStatus.ACTIVE)
            .orElseThrow(() -> ApiException.unprocessable("INVALID_VOLUNTEER", "Target must be an active volunteer"));

        Instant now = clock.instant();
        Long fromUser = pickup.getVolunteerId() != null ? pickup.getVolunteerId() : user.userId();

        CustodyTransferEntity transfer = new CustodyTransferEntity();
        transfer.setPickupId(pickup.getId());
        transfer.setFromUserId(fromUser);
        transfer.setToUserId(target.getId());
        transfer.setReason(req.reason().trim());
        transfer.setAuthorizedByUserId(user.userId());
        transfer.setTransferredAt(now);
        transfer = custodyTransferRepository.save(transfer);

        pickup.setVolunteerId(target.getId());
        pickup.setUpdatedAt(now);
        pickupRepository.save(pickup);

        return ResponseEntity.ok(transfer);
    }

    public record CancelAssignmentRequest(String reason) {}
    public record CustodyTransferRequest(@NotNull Long toVolunteerUserId, @NotBlank String reason) {}
}

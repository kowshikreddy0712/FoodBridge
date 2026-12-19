package com.foodbridge.reservation;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import com.foodbridge.auth.UserRole;
import com.foodbridge.common.api.PageResponse;
import com.foodbridge.common.config.UserPrincipal;
import com.foodbridge.common.exception.ApiException;
import com.foodbridge.listing.FoodListing;
import com.foodbridge.listing.FoodListingRepository;
import com.foodbridge.notification.AuditService;
import com.foodbridge.organization.OrganizationService;
import com.foodbridge.organization.OrganizationType;

@Service
public class ReservationService {
    private final ReservationRepository reservationRepository;
    private final FoodListingRepository listingRepository;
    private final OrganizationService organizationService;
    private final AuditService auditService;
    private final Clock clock;

    public ReservationService(
        ReservationRepository reservationRepository,
        FoodListingRepository listingRepository,
        OrganizationService organizationService,
        AuditService auditService,
        Clock clock
    ) {
        this.reservationRepository = reservationRepository;
        this.listingRepository = listingRepository;
        this.organizationService = organizationService;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional
    public ReservationResponse reserve(Long listingId, ReserveRequest request, UserPrincipal principal) {
        var org = organizationService.requireApprovedOrganization(
            principal.organizationId(), OrganizationType.RECIPIENT_ORG);
        Instant now = clock.instant();
        FoodListing listing = listingRepository.findByIdForUpdate(listingId)
            .orElseThrow(() -> ApiException.notFound("Food listing not found"));
        listing.reserve(request.requestedQty(), now);
        listing = listingRepository.save(listing);

        Reservation reservation = reservationRepository.save(new Reservation(
            listingId,
            org.getId(),
            principal.userId(),
            request.requestedQty(),
            now.plus(Duration.ofMinutes(30)),
            now
        ));
        auditService.record(
            "RESERVATION", reservation.getId(), principal.userId(),
            "CREATE_RESERVATION", null, reservation.getStatus().name(),
            "Reserved " + request.requestedQty() + " " + listing.getUnit()
        );
        return ReservationResponse.from(reservation, listing);
    }

    @Transactional(readOnly = true)
    public PageResponse<ReservationResponse> listForAccount(UserPrincipal principal, int page, int size) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Reservation> reservations;
        if (principal.role() == UserRole.ADMIN) {
            reservations = reservationRepository.findAll(pageable);
        } else if (principal.role() == UserRole.DONOR && principal.organizationId() != null) {
            reservations = reservationRepository.findByDonorOrgId(principal.organizationId(), pageable);
        } else if (principal.role() == UserRole.RECIPIENT && principal.organizationId() != null) {
            reservations = reservationRepository.findByRecipientOrgIdOrderByCreatedAtDesc(
                principal.organizationId(), pageable);
        } else {
            throw ApiException.forbidden("User is not associated with an organization");
        }
        return PageResponse.from(reservations.map(this::toResponse));
    }

    private ReservationResponse toResponse(Reservation reservation) {
        FoodListing listing = listingRepository.findById(reservation.getListingId())
            .orElseThrow(() -> ApiException.notFound("Food listing not found"));
        return ReservationResponse.from(reservation, listing);
    }

    public record ReserveRequest(
        @NotNull @DecimalMin("0.001") BigDecimal requestedQty
    ) {}

    public record ReservationResponse(
        Long id,
        Long listingId,
        String listingTitle,
        String district,
        String unit,
        Long recipientOrgId,
        BigDecimal requestedQty,
        ReservationStatus status,
        Instant pickupSlotAt,
        Instant holdExpiresAt,
        Instant createdAt
    ) {
        public static ReservationResponse from(Reservation reservation, FoodListing listing) {
            return new ReservationResponse(
                reservation.getId(),
                reservation.getListingId(),
                listing.getTitle(),
                listing.getPickupDistrict(),
                listing.getUnit().name(),
                reservation.getRecipientOrgId(),
                reservation.getRequestedQty(),
                reservation.getStatus(),
                reservation.getPickupSlotAt(),
                reservation.getHoldExpiresAt(),
                reservation.getCreatedAt()
            );
        }
    }
}

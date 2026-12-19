package com.foodbridge.common.admin;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.validation.constraints.NotNull;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.foodbridge.auth.User;
import com.foodbridge.auth.UserRepository;
import com.foodbridge.auth.UserRole;
import com.foodbridge.auth.UserStatus;
import com.foodbridge.common.api.PageResponse;
import com.foodbridge.common.config.UserPrincipal;
import com.foodbridge.common.exception.ApiException;
import com.foodbridge.listing.FoodListingRepository;
import com.foodbridge.listing.ListingStatus;
import com.foodbridge.notification.AuditEvent;
import com.foodbridge.notification.AuditEventRepository;
import com.foodbridge.notification.AuditService;
import com.foodbridge.organization.OrganizationRepository;
import com.foodbridge.organization.VerificationStatus;
import com.foodbridge.reservation.ReservationRepository;
import com.foodbridge.reservation.ReservationStatus;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final FoodListingRepository listingRepository;
    private final ReservationRepository reservationRepository;
    private final AuditEventRepository auditEventRepository;
    private final AuditService auditService;
    private final Clock clock;

    public AdminController(
        UserRepository userRepository,
        OrganizationRepository organizationRepository,
        FoodListingRepository listingRepository,
        ReservationRepository reservationRepository,
        AuditEventRepository auditEventRepository,
        AuditService auditService,
        Clock clock
    ) {
        this.userRepository = userRepository;
        this.organizationRepository = organizationRepository;
        this.listingRepository = listingRepository;
        this.reservationRepository = reservationRepository;
        this.auditEventRepository = auditEventRepository;
        this.auditService = auditService;
        this.clock = clock;
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalUsers", userRepository.count());
        stats.put("totalOrganizations", organizationRepository.count());
        stats.put("pendingOrganizations",
            organizationRepository.findByVerificationStatus(
                VerificationStatus.PENDING, PageRequest.of(0, 1)).getTotalElements());
        stats.put("approvedOrganizations",
            organizationRepository.findByVerificationStatus(
                VerificationStatus.APPROVED, PageRequest.of(0, 1)).getTotalElements());
        stats.put("rejectedOrganizations",
            organizationRepository.findByVerificationStatus(
                VerificationStatus.REJECTED, PageRequest.of(0, 1)).getTotalElements());
        stats.put("totalListings", listingRepository.count());
        stats.put("availableListings",
            listingRepository.search(ListingStatus.AVAILABLE, null, null, null,
                PageRequest.of(0, 1)).getTotalElements());
        stats.put("expiredListings",
            listingRepository.findByStatusAndExpiryAtBefore(
                ListingStatus.AVAILABLE, clock.instant()).size());
        stats.put("totalReservations", reservationRepository.count());
        stats.put("completedPickups", reservationRepository
            .findAll().stream().filter(r -> r.getStatus() == ReservationStatus.VERIFIED).count());
        stats.put("verifiedQuantity", reservationRepository
            .findAll().stream()
            .filter(r -> r.getStatus() == ReservationStatus.VERIFIED)
            .map(r -> r.getVerifiedQty() == null ? java.math.BigDecimal.ZERO : r.getVerifiedQty())
            .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add));
        stats.put("auditEvents", auditEventRepository.count());
        return stats;
    }

    @GetMapping("/users")
    public ResponseEntity<PageResponse<UserAdminResponse>> users(
        @RequestParam(required = false) UserRole role,
        @RequestParam(required = false) String search,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        String query = search == null ? null : search.trim().toLowerCase();
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ResponseEntity.ok(PageResponse.from(
            userRepository.searchUsers(role, query, pageable).map(UserAdminResponse::from)));
    }

    @PatchMapping("/users/{id}/status")
    public ResponseEntity<UserAdminResponse> updateUserStatus(
        @PathVariable Long id,
        @RequestBody UserStatusRequest request,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        User user = userRepository.findById(id)
            .orElseThrow(() -> ApiException.notFound("User not found"));
        UserStatus previous = user.getStatus();
        user.setStatus(request.status(), clock.instant());
        userRepository.save(user);
        auditService.record("USER", id, principal.userId(), "UPDATE_USER_STATUS",
            previous.name(), request.status().name(), null);
        return ResponseEntity.ok(UserAdminResponse.from(user));
    }

    @GetMapping("/audit")
    public ResponseEntity<PageResponse<AuditEvent>> audit(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "30") int size
    ) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ResponseEntity.ok(PageResponse.from(auditEventRepository.findAll(pageable)));
    }

    public record UserStatusRequest(@NotNull UserStatus status) {}

    public record UserAdminResponse(
        Long id,
        String name,
        String email,
        UserRole role,
        UserStatus status,
        Long organizationId,
        Instant createdAt
    ) {
        public static UserAdminResponse from(User user) {
            return new UserAdminResponse(
                user.getId(), user.getName(), user.getEmail(), user.getRole(),
                user.getStatus(), user.getOrganizationId(), user.getCreatedAt()
            );
        }
    }
}

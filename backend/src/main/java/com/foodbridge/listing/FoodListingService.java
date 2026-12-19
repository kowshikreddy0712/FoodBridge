package com.foodbridge.listing;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.foodbridge.common.api.PageResponse;
import com.foodbridge.common.config.UserPrincipal;
import com.foodbridge.common.exception.ApiException;
import com.foodbridge.common.location.AndhraPradeshDistricts;
import com.foodbridge.notification.AuditService;
import com.foodbridge.organization.OrganizationService;
import com.foodbridge.organization.OrganizationType;

@Service
public class FoodListingService {
    private final FoodListingRepository listingRepository;
    private final OrganizationService organizationService;
    private final AuditService auditService;
    private final Clock clock;

    public FoodListingService(
        FoodListingRepository listingRepository,
        OrganizationService organizationService,
        AuditService auditService,
        Clock clock
    ) {
        this.listingRepository = listingRepository;
        this.organizationService = organizationService;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional
    public ListingResponse create(CreateListingRequest req, UserPrincipal principal) {
        var org = organizationService.requireApprovedOrganization(principal.organizationId(), OrganizationType.DONOR_ORG);
        Instant now = clock.instant();
        validateTimeline(req.preparedAt(), req.expiryAt(), now);
        validateAllergens(req.allergenStatus(), req.allergens());
        validatePickupDistrict(req.pickupDistrict());

        FoodListing listing = new FoodListing(
            org.getId(),
            principal.userId(),
            req.title().trim(),
            req.category().trim(),
            req.quantity(),
            req.unit(),
            req.preparedAt(),
            req.expiryAt(),
            req.storageNotes(),
            req.allergenStatus(),
            req.allergens(),
            req.pickupArea(),
            req.pickupDistrict(),
            req.pickupAddress(),
            req.imageUrl(),
            Boolean.TRUE.equals(req.publishNow()) && Boolean.TRUE.equals(req.donorAttested()),
            now
        );

        if (Boolean.TRUE.equals(req.publishNow())) {
            listing.publish(Boolean.TRUE.equals(req.donorAttested()), now);
        }

        listing = listingRepository.save(listing);
        auditService.record(
            "FOOD_LISTING", listing.getId(), principal.userId(),
            "CREATE_LISTING", null, listing.getStatus().name(),
            "Created listing '" + listing.getTitle() + "'"
        );
        return ListingResponse.from(listing);
    }

    @Transactional
    public ListingResponse publish(Long id, PublishListingRequest req, UserPrincipal principal) {
        FoodListing listing = findOwnedListing(id, principal);
        ListingStatus from = listing.getStatus();
        listing.publish(req != null && Boolean.TRUE.equals(req.donorAttested()), clock.instant());
        listing = listingRepository.save(listing);

        auditService.record(
            "FOOD_LISTING", listing.getId(), principal.userId(),
            "PUBLISH_LISTING", from.name(), listing.getStatus().name(), null
        );
        return ListingResponse.from(listing);
    }

    @Transactional(readOnly = true)
    public PageResponse<ListingResponse> search(
        ListingStatus status,
        String category,
        String pickupArea,
        Long donorOrgId,
        int page,
        int size
    ) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "expiryAt"));
        var result = listingRepository.search(status, blankToNull(category), blankToNull(pickupArea), donorOrgId, pageable)
            .map(ListingResponse::from);
        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public PageResponse<ListingResponse> listDonorListings(UserPrincipal principal, int page, int size) {
        if (principal.organizationId() == null) {
            throw ApiException.forbidden("User is not associated with a donor organization");
        }
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResponse.from(
            listingRepository.findByDonorOrgId(principal.organizationId(), pageable)
                .map(ListingResponse::from)
        );
    }

    @Transactional(readOnly = true)
    public ListingResponse getById(Long id) {
        return ListingResponse.from(findOrThrow(id));
    }

    @Transactional
    public ListingResponse update(Long id, UpdateListingRequest req, UserPrincipal principal) {
        FoodListing listing = findOwnedListing(id, principal);
        Instant now = clock.instant();
        validateTimeline(req.preparedAt(), req.expiryAt(), now);
        validateAllergens(req.allergenStatus(), req.allergens());
        validatePickupDistrict(req.pickupDistrict());

        listing.updateDetails(
            req.title().trim(),
            req.category().trim(),
            req.quantity(),
            req.unit(),
            req.preparedAt(),
            req.expiryAt(),
            req.storageNotes(),
            req.allergenStatus(),
            req.allergens(),
            req.pickupArea(),
            req.pickupDistrict(),
            req.pickupAddress(),
            req.imageUrl(),
            now
        );
        listing = listingRepository.save(listing);
        auditService.record(
            "FOOD_LISTING", listing.getId(), principal.userId(),
            "UPDATE_LISTING", listing.getStatus().name(), listing.getStatus().name(), null
        );
        return ListingResponse.from(listing);
    }

    @Transactional
    public ListingResponse cancel(Long id, UserPrincipal principal) {
        FoodListing listing = findOwnedListing(id, principal);
        ListingStatus from = listing.getStatus();
        listing.cancel(clock.instant());
        listing = listingRepository.save(listing);
        auditService.record(
            "FOOD_LISTING", listing.getId(), principal.userId(),
            "CANCEL_LISTING", from.name(), listing.getStatus().name(), null
        );
        return ListingResponse.from(listing);
    }

    public FoodListing findOrThrow(Long id) {
        return listingRepository.findById(id)
            .orElseThrow(() -> ApiException.notFound("Food listing not found"));
    }

    private FoodListing findOwnedListing(Long id, UserPrincipal principal) {
        organizationService.requireApprovedOrganization(principal.organizationId(), OrganizationType.DONOR_ORG);
        FoodListing listing = findOrThrow(id);
        if (!listing.getDonorOrgId().equals(principal.organizationId())) {
            throw ApiException.forbidden("You can only modify listings owned by your donor organization");
        }
        return listing;
    }

    private void validateTimeline(Instant preparedAt, Instant expiryAt, Instant now) {
        if (!expiryAt.isAfter(now)) {
            throw ApiException.badRequest("INVALID_EXPIRY", "expiryAt must be in the future");
        }
        if (preparedAt != null && !expiryAt.isAfter(preparedAt)) {
            throw ApiException.badRequest("INVALID_PREPARED_TIME", "expiryAt must be after preparedAt");
        }
    }

    private void validateAllergens(AllergenStatus status, String allergens) {
        if (status == AllergenStatus.DECLARED && (allergens == null || allergens.isBlank())) {
            throw ApiException.badRequest("ALLERGENS_REQUIRED",
                "Provide allergens details when allergenStatus is DECLARED");
        }
    }

    private void validatePickupDistrict(String district) {
        if (!AndhraPradeshDistricts.contains(district)) {
            throw ApiException.badRequest("INVALID_DISTRICT", "Select a valid Andhra Pradesh district");
        }
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    public record CreateListingRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 80) String category,
        @NotNull @DecimalMin("0.001") BigDecimal quantity,
        @NotNull FoodUnit unit,
        Instant preparedAt,
        @NotNull Instant expiryAt,
        String storageNotes,
        @NotNull AllergenStatus allergenStatus,
        @Size(max = 500) String allergens,
        @Size(max = 120) String pickupArea,
        @NotBlank @Size(max = 80) String pickupDistrict,
        @Size(max = 255) String pickupAddress,
        @Size(max = 500) String imageUrl,
        Boolean donorAttested,
        Boolean publishNow
    ) {}

    public record UpdateListingRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 80) String category,
        @NotNull @DecimalMin("0.001") BigDecimal quantity,
        @NotNull FoodUnit unit,
        Instant preparedAt,
        @NotNull Instant expiryAt,
        String storageNotes,
        @NotNull AllergenStatus allergenStatus,
        @Size(max = 500) String allergens,
        @Size(max = 120) String pickupArea,
        @NotBlank @Size(max = 80) String pickupDistrict,
        @Size(max = 255) String pickupAddress,
        @Size(max = 500) String imageUrl
    ) {}

    public record PublishListingRequest(Boolean donorAttested) {}

    public record ListingResponse(
        Long id,
        Long donorOrgId,
        String title,
        String category,
        BigDecimal quantity,
        BigDecimal reservedQty,
        BigDecimal availableQty,
        FoodUnit unit,
        Instant preparedAt,
        Instant expiryAt,
        String storageNotes,
        AllergenStatus allergenStatus,
        String allergens,
        String pickupArea,
        String pickupDistrict,
        String pickupAddress,
        String imageUrl,
        boolean donorAttested,
        ListingStatus status,
        Instant publishedAt,
        Instant createdAt,
        Instant updatedAt
    ) {
        public static ListingResponse from(FoodListing l) {
            return new ListingResponse(
                l.getId(),
                l.getDonorOrgId(),
                l.getTitle(),
                l.getCategory(),
                l.getQuantity(),
                l.getReservedQty(),
                l.availableQty(),
                l.getUnit(),
                l.getPreparedAt(),
                l.getExpiryAt(),
                l.getStorageNotes(),
                l.getAllergenStatus(),
                l.getAllergens(),
                l.getPickupArea(),
                l.getPickupDistrict(),
                l.getPickupAddress(),
                l.getImageUrl(),
                l.isDonorAttested(),
                l.getStatus(),
                l.getPublishedAt(),
                l.getCreatedAt(),
                l.getUpdatedAt()
            );
        }
    }
}

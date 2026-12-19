package com.foodbridge.event;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.foodbridge.auth.AuthenticatedUser;
import com.foodbridge.auth.UserEntity;
import com.foodbridge.auth.UserRepository;
import com.foodbridge.auth.UserRole;
import com.foodbridge.availability.AvailabilityService;
import com.foodbridge.common.api.ApiException;
import com.foodbridge.common.audit.DomainEventWriter;
import com.foodbridge.common.config.FoodBridgeProperties;
import com.foodbridge.listing.AllergenStatus;
import com.foodbridge.listing.FoodListingEntity;
import com.foodbridge.listing.FoodListingRepository;
import com.foodbridge.listing.ListingAllergenEntity;
import com.foodbridge.listing.ListingAllergenId;
import com.foodbridge.listing.ListingAllergenRepository;
import com.foodbridge.listing.ListingPolicy;
import com.foodbridge.listing.ListingStatus;
import com.foodbridge.listing.ListingUnit;
import com.foodbridge.notification.OutboxWriter;
import com.foodbridge.organization.OrganizationEntity;
import com.foodbridge.organization.OrganizationMemberRepository;
import com.foodbridge.organization.OrganizationPolicy;
import com.foodbridge.organization.OrganizationRepository;
import com.foodbridge.organization.OrganizationType;
import com.foodbridge.organization.VerificationStatus;
import com.foodbridge.pickup.VolunteerProfileEntity;
import com.foodbridge.pickup.VolunteerProfileRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EventService {
    private final EventRepository eventRepository;
    private final OrganizationPolicy organizationPolicy;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final AvailabilityService availabilityService;
    private final VolunteerProfileRepository volunteerProfileRepository;
    private final UserRepository userRepository;
    private final FoodListingRepository listingRepository;
    private final ListingAllergenRepository allergenRepository;
    private final ListingPolicy listingPolicy;
    private final DomainEventWriter domainEventWriter;
    private final OutboxWriter outboxWriter;
    private final FoodBridgeProperties properties;
    private final Clock clock;

    @Transactional
    public EventDto create(AuthenticatedUser user, CreateEventRequest req) {
        if (user.role() != UserRole.DONOR) {
            throw ApiException.forbidden("DONOR_REQUIRED", "Only approved donors can register events");
        }
        OrganizationEntity donorOrg = organizationPolicy.requireApprovedOrganization(
            user.userId(), OrganizationType.DONOR_ORG);

        if (!req.endTime().isAfter(req.startTime())) {
            throw ApiException.unprocessable("INVALID_EVENT_RANGE", "Event end time must be after start time");
        }

        Instant now = clock.instant();
        BigDecimal estimated = req.estimatedSurplusQty() != null
            ? req.estimatedSurplusQty()
            : computeEstimatedSurplus(req.preparedQty(), req.expectedGuests(), req.unit());

        EventEntity event = new EventEntity();
        event.setDonorOrgId(donorOrg.getId());
        event.setCreatedByUserId(user.userId());
        event.setEventName(req.eventName().trim());
        event.setCategory(req.category());
        event.setVenueName(req.venueName().trim());
        event.setAreaName(req.areaName() != null ? req.areaName().trim() : donorOrg.getServiceArea());
        event.setAddress(req.address().trim());
        event.setLatitude(req.latitude());
        event.setLongitude(req.longitude());
        event.setStartTime(req.startTime());
        event.setEndTime(req.endTime());
        event.setExpectedGuests(req.expectedGuests());
        event.setPreparedQty(req.preparedQty());
        event.setUnit(req.unit());
        event.setEstimatedSurplusQty(estimated);
        event.setExpectedSurplusTime(req.expectedSurplusTime() != null ? req.expectedSurplusTime() : req.endTime());
        event.setFoodCategories(req.foodCategories().trim());
        event.setStorageFacilities(req.storageFacilities());
        event.setContactInfo(req.contactInfo());
        event.setContactDisclosureAuthorized(Boolean.TRUE.equals(req.contactDisclosureAuthorized()));
        event.setStatus(req.startTime().isAfter(now) ? EventStatus.UPCOMING : EventStatus.ONGOING);
        event.setCreatedAt(now);
        event.setUpdatedAt(now);
        event = eventRepository.save(event);

        domainEventWriter.record("EVENT", String.valueOf(event.getId()), user.userId(),
            null, event.getStatus().name(),
            Map.of("estimatedSurplusQty", event.getEstimatedSurplusQty(), "unit", event.getUnit().name()));

        return toDto(event, user);
    }

    @Transactional(readOnly = true)
    public List<EventDto> list(AuthenticatedUser user) {
        if (user.role() == UserRole.DONOR) {
            OrganizationEntity donorOrg = organizationPolicy.requireUserOrganization(
                user.userId(), OrganizationType.DONOR_ORG);
            return eventRepository.findByDonorOrgIdOrderByStartTimeAsc(donorOrg.getId())
                .stream().map(e -> toDto(e, user)).toList();
        }
        return eventRepository.findByStatusInOrderByStartTimeAsc(
                List.of(EventStatus.UPCOMING, EventStatus.ONGOING, EventStatus.SURPLUS_CONFIRMED, EventStatus.LISTED))
            .stream().map(e -> toDto(e, user)).toList();
    }

    @Transactional(readOnly = true)
    public EventDto getById(AuthenticatedUser user, Long eventId) {
        EventEntity event = eventRepository.findById(eventId)
            .orElseThrow(() -> ApiException.notFound("Event not found"));
        return toDto(event, user);
    }

    @Transactional
    public EventDto update(AuthenticatedUser user, Long eventId, UpdateEventRequest req) {
        EventEntity event = requireOwnedEvent(user, eventId);
        if (event.getStatus() == EventStatus.CANCELLED || event.getStatus() == EventStatus.COMPLETED) {
            throw ApiException.conflict("EVENT_TERMINAL", "Cannot update event in status " + event.getStatus());
        }
        if (req.updatedAttendance() != null) {
            event.setUpdatedAttendance(req.updatedAttendance());
        }
        if (req.preparedQty() != null) {
            event.setPreparedQty(req.preparedQty());
        }
        if (req.estimatedSurplusQty() != null) {
            event.setEstimatedSurplusQty(req.estimatedSurplusQty());
        } else {
            int guests = event.getUpdatedAttendance() != null ? event.getUpdatedAttendance() : event.getExpectedGuests();
            event.setEstimatedSurplusQty(computeEstimatedSurplus(event.getPreparedQty(), guests, event.getUnit()));
        }
        if (req.status() != null && req.status() != EventStatus.LISTED && req.status() != EventStatus.SURPLUS_CONFIRMED) {
            event.setStatus(req.status());
        }
        event.setUpdatedAt(clock.instant());
        event = eventRepository.save(event);
        return toDto(event, user);
    }

    @Transactional
    public EventDto confirmSurplus(AuthenticatedUser user, Long eventId, ConfirmSurplusRequest req) {
        EventEntity event = requireOwnedEvent(user, eventId);
        if (event.getStatus() == EventStatus.CANCELLED) {
            throw ApiException.conflict("EVENT_CANCELLED", "Cancelled events cannot confirm surplus");
        }
        if (event.getLinkedListingId() != null) {
            throw ApiException.conflict("EVENT_ALREADY_LISTED", "Event already has a published listing");
        }
        Instant now = clock.instant();
        String from = event.getStatus().name();
        event.setConfirmedSurplusQty(req.confirmedSurplusQty());
        if (req.updatedAttendance() != null) {
            event.setUpdatedAttendance(req.updatedAttendance());
        }
        event.setStatus(EventStatus.SURPLUS_CONFIRMED);
        event.setUpdatedAt(now);
        event = eventRepository.save(event);

        domainEventWriter.record("EVENT", String.valueOf(event.getId()), user.userId(),
            from, EventStatus.SURPLUS_CONFIRMED.name(),
            Map.of("confirmedSurplusQty", event.getConfirmedSurplusQty()));

        List<Long> recipientUsers = organizationRepository.findByTypeAndVerificationStatus(
                OrganizationType.RECIPIENT_ORG, VerificationStatus.APPROVED).stream()
            .flatMap(org -> memberRepository.findByIdOrgId(org.getId()).stream())
            .map(m -> m.getId().getUserId())
            .distinct()
            .toList();
        outboxWriter.enqueue(
            "EVENT_SURPLUS_CONFIRMED:" + event.getId(),
            "EVENT_SURPLUS_CONFIRMED",
            recipientUsers,
            "Event surplus confirmed: " + event.getEventName(),
            event.getConfirmedSurplusQty() + " " + event.getUnit() + " confirmed at " + event.getVenueName(),
            Map.of("eventId", event.getId())
        );

        return toDto(event, user);
    }

    @Transactional
    public EventDto publishListing(AuthenticatedUser user, Long eventId, PublishEventListingRequest req) {
        EventEntity event = requireOwnedEvent(user, eventId);
        if (event.getLinkedListingId() != null) {
            throw ApiException.conflict("DUPLICATE_EVENT_LISTING",
                "A food listing has already been created for this event (listing #" + event.getLinkedListingId() + ")");
        }
        if (event.getConfirmedSurplusQty() == null || event.getConfirmedSurplusQty().compareTo(BigDecimal.ZERO) <= 0) {
            throw ApiException.unprocessable("SURPLUS_NOT_CONFIRMED",
                "Confirm actual surplus quantity before publishing an event food listing");
        }

        Instant now = clock.instant();
        FoodListingEntity listing = new FoodListingEntity();
        listing.setDonorOrgId(event.getDonorOrgId());
        listing.setCreatedByUserId(user.userId());
        listing.setTitle(req.title() != null && !req.title().isBlank()
            ? req.title().trim() : event.getEventName() + " Surplus");
        listing.setCategory(req.foodCategory() != null && !req.foodCategory().isBlank()
            ? req.foodCategory().trim() : "Prepared Meals");
        listing.setQuantity(event.getConfirmedSurplusQty());
        listing.setReservedQty(BigDecimal.ZERO);
        listing.setUnit(event.getUnit());
        listing.setPreparedAt(req.preparedAt());
        listing.setExpiryAt(req.expiryAt());
        listing.setStorageNotes(req.storageNotes().trim());
        listing.setAllergenStatus(req.allergenStatus());
        listing.setStatus(ListingStatus.AVAILABLE);
        listing.setSourceType("EVENT");
        listing.setEventId(event.getId());
        listing.setPickupArea(event.getAreaName());
        listing.setPickupAddress(event.getAddress());
        listing.setLatitude(event.getLatitude());
        listing.setLongitude(event.getLongitude());

        List<String> allergens = req.allergens() == null ? List.of() : req.allergens();
        listingPolicy.validateMandatorySafetyFields(listing, allergens, req.attestationAccepted(), now);

        listing.setAttestedByUserId(user.userId());
        listing.setAttestedAt(now);
        listing.setAttestationVersion(properties.getWorkflow().getAttestationVersion());
        listing.setPublishedAt(now);
        listing.setCreatedAt(now);
        listing.setUpdatedAt(now);
        listing = listingRepository.save(listing);

        if (req.allergenStatus() == AllergenStatus.DECLARED) {
            for (String a : allergens) {
                allergenRepository.save(new ListingAllergenEntity(new ListingAllergenId(listing.getId(), a.trim())));
            }
        }

        event.setLinkedListingId(listing.getId());
        event.setStatus(EventStatus.LISTED);
        event.setUpdatedAt(now);
        eventRepository.save(event);

        domainEventWriter.record("EVENT", String.valueOf(event.getId()), user.userId(),
            EventStatus.SURPLUS_CONFIRMED.name(), EventStatus.LISTED.name(),
            Map.of("listingId", listing.getId()));

        return toDto(event, user);
    }

    private EventEntity requireOwnedEvent(AuthenticatedUser user, Long eventId) {
        if (user.role() != UserRole.DONOR) {
            throw ApiException.forbidden("DONOR_REQUIRED", "Only donor owners can manage events");
        }
        OrganizationEntity donorOrg = organizationPolicy.requireApprovedOrganization(
            user.userId(), OrganizationType.DONOR_ORG);
        EventEntity event = eventRepository.findById(eventId)
            .orElseThrow(() -> ApiException.notFound("Event not found"));
        if (!event.getDonorOrgId().equals(donorOrg.getId())) {
            throw ApiException.notFound("Event not found");
        }
        return event;
    }

    private BigDecimal computeEstimatedSurplus(BigDecimal preparedQty, int guests, ListingUnit unit) {
        if (unit == ListingUnit.PORTION) {
            BigDecimal diff = preparedQty.subtract(BigDecimal.valueOf(guests));
            if (diff.compareTo(BigDecimal.ZERO) > 0) {
                return diff;
            }
        }
        return preparedQty.multiply(new BigDecimal("0.15")).setScale(3, RoundingMode.HALF_UP);
    }

    private EventDto toDto(EventEntity e, AuthenticatedUser viewer) {
        boolean isOwner = viewer.role() == UserRole.DONOR
            && memberRepository.existsByIdOrgIdAndIdUserId(e.getDonorOrgId(), viewer.userId());
        String disclosedContact = (isOwner || e.isContactDisclosureAuthorized()) ? e.getContactInfo() : null;

        List<OrganizationEntity> recipientOrgs = organizationRepository.findByTypeAndVerificationStatus(
            OrganizationType.RECIPIENT_ORG, VerificationStatus.APPROVED);
        Map<Long, AvailabilityService.WindowCheckResult> availabilityByOrg = availabilityService
            .evaluateOrganizationAvailabilityBatch(
                recipientOrgs.stream().map(OrganizationEntity::getId).toList(),
                e.getExpectedSurplusTime());
        List<TentativePlanItem> tentativeRecipients = new ArrayList<>();
        for (OrganizationEntity org : recipientOrgs) {
            AvailabilityService.WindowCheckResult check = availabilityByOrg.get(org.getId());
            if (check != null && check.open()) {
                tentativeRecipients.add(new TentativePlanItem(org.getId(), org.getName(), org.getCategory(), check.reason()));
            }
        }

        List<VolunteerProfileEntity> volunteerProfiles = volunteerProfileRepository.findAll().stream()
            .limit(5)
            .toList();
        Set<Long> volunteerIds = volunteerProfiles.stream()
            .map(VolunteerProfileEntity::getUserId)
            .collect(Collectors.toSet());
        Map<Long, String> volunteerNamesById = userRepository.findAllById(volunteerIds).stream()
            .collect(Collectors.toMap(UserEntity::getId, UserEntity::getName));
        List<TentativeVolunteer> tentativeVolunteers = volunteerProfiles.stream()
            .map(vp -> new TentativeVolunteer(
                vp.getUserId(),
                volunteerNamesById.getOrDefault(vp.getUserId(), "Volunteer"),
                vp.getServiceArea(),
                vp.isNightRescueAvailable()))
            .toList();

        String donorOrgName = organizationRepository.findById(e.getDonorOrgId())
            .map(OrganizationEntity::getName).orElse("Donor #" + e.getDonorOrgId());

        return new EventDto(
            e.getId(),
            e.getDonorOrgId(),
            donorOrgName,
            e.getEventName(),
            e.getCategory(),
            e.getVenueName(),
            e.getAreaName(),
            isOwner ? e.getAddress() : e.getAreaName(),
            e.getStartTime(),
            e.getEndTime(),
            e.getExpectedGuests(),
            e.getUpdatedAttendance(),
            e.getPreparedQty(),
            e.getUnit(),
            e.getEstimatedSurplusQty(),
            e.getConfirmedSurplusQty(),
            e.getExpectedSurplusTime(),
            e.getFoodCategories(),
            e.getStorageFacilities(),
            disclosedContact,
            e.getStatus(),
            e.getLinkedListingId(),
            tentativeRecipients,
            tentativeVolunteers,
            "Estimated surplus and advance plans are tentative and do not represent confirmed available food."
        );
    }

    public record CreateEventRequest(
        @NotBlank @Size(max = 200) String eventName,
        @NotNull EventCategory category,
        @NotBlank @Size(max = 200) String venueName,
        @Size(max = 100) String areaName,
        @NotBlank @Size(max = 255) String address,
        BigDecimal latitude,
        BigDecimal longitude,
        @NotNull Instant startTime,
        @NotNull Instant endTime,
        @Min(1) int expectedGuests,
        @NotNull @DecimalMin("0.001") BigDecimal preparedQty,
        @NotNull ListingUnit unit,
        BigDecimal estimatedSurplusQty,
        Instant expectedSurplusTime,
        @NotBlank @Size(max = 255) String foodCategories,
        @Size(max = 255) String storageFacilities,
        @Size(max = 255) String contactInfo,
        Boolean contactDisclosureAuthorized
    ) {}

    public record UpdateEventRequest(
        Integer updatedAttendance,
        BigDecimal preparedQty,
        BigDecimal estimatedSurplusQty,
        EventStatus status
    ) {}

    public record ConfirmSurplusRequest(
        @NotNull @DecimalMin("0.001") BigDecimal confirmedSurplusQty,
        Integer updatedAttendance
    ) {}

    public record PublishEventListingRequest(
        String title,
        String foodCategory,
        @NotNull Instant preparedAt,
        @NotNull Instant expiryAt,
        @NotBlank String storageNotes,
        @NotNull AllergenStatus allergenStatus,
        List<String> allergens,
        boolean attestationAccepted
    ) {}

    public record TentativePlanItem(Long orgId, String name, String category, String availabilityNote) {}
    public record TentativeVolunteer(Long userId, String name, String serviceArea, boolean nightRescueAvailable) {}

    public record EventDto(
        Long id,
        Long donorOrgId,
        String donorOrgName,
        String eventName,
        EventCategory category,
        String venueName,
        String areaName,
        String address,
        Instant startTime,
        Instant endTime,
        int expectedGuests,
        Integer updatedAttendance,
        BigDecimal preparedQty,
        ListingUnit unit,
        BigDecimal estimatedSurplusQty,
        BigDecimal confirmedSurplusQty,
        Instant expectedSurplusTime,
        String foodCategories,
        String storageFacilities,
        String contactInfo,
        EventStatus status,
        Long linkedListingId,
        List<TentativePlanItem> tentativeRecipients,
        List<TentativeVolunteer> tentativeVolunteers,
        String estimateDisclaimer
    ) {}
}

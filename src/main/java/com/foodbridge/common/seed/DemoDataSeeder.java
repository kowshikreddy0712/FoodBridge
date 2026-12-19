package com.foodbridge.common.seed;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import com.foodbridge.auth.UserEntity;
import com.foodbridge.auth.UserRepository;
import com.foodbridge.auth.UserRole;
import com.foodbridge.auth.UserStatus;
import com.foodbridge.common.area.AreaEntity;
import com.foodbridge.common.area.AreaRepository;
import com.foodbridge.common.config.FoodBridgeProperties;
import com.foodbridge.feedback.NgoFeedback;
import com.foodbridge.feedback.NgoFeedbackRepository;
import com.foodbridge.listing.AllergenStatus;
import com.foodbridge.listing.FoodListingEntity;
import com.foodbridge.listing.FoodListingRepository;
import com.foodbridge.listing.ListingAllergenEntity;
import com.foodbridge.listing.ListingAllergenId;
import com.foodbridge.listing.ListingAllergenRepository;
import com.foodbridge.listing.ListingStatus;
import com.foodbridge.listing.ListingUnit;
import com.foodbridge.organization.MembershipRole;
import com.foodbridge.organization.OrganizationEntity;
import com.foodbridge.organization.OrganizationMemberEntity;
import com.foodbridge.organization.OrganizationMemberId;
import com.foodbridge.organization.OrganizationMemberRepository;
import com.foodbridge.organization.OrganizationRepository;
import com.foodbridge.organization.OrganizationType;
import com.foodbridge.organization.VerificationStatus;
import com.foodbridge.pickup.PickupEntity;
import com.foodbridge.pickup.PickupRepository;
import com.foodbridge.pickup.PickupStatus;
import com.foodbridge.pickup.VolunteerProfileController;
import com.foodbridge.rating.NeedReportEntity;
import com.foodbridge.rating.NeedReportRepository;
import com.foodbridge.request.FoodRequestEntity;
import com.foodbridge.request.FoodRequestRepository;
import com.foodbridge.request.FoodRequestStatus;
import com.foodbridge.request.RequestUrgency;
import com.foodbridge.visit.BusinessProspectEntity;
import com.foodbridge.visit.BusinessProspectRepository;
import com.foodbridge.reservation.ConfirmationCodeService;
import com.foodbridge.reservation.ReservationEntity;
import com.foodbridge.reservation.ReservationRepository;
import com.foodbridge.reservation.ReservationStatus;
import com.foodbridge.verification.DonationVerificationEntity;
import com.foodbridge.verification.DonationVerificationRepository;
import com.foodbridge.verification.VerificationParty;
import com.foodbridge.verification.VerificationPartyStatus;
import com.foodbridge.verification.VerificationSubmissionEntity;
import com.foodbridge.verification.VerificationSubmissionId;
import com.foodbridge.verification.VerificationSubmissionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class DemoDataSeeder implements ApplicationRunner {
    private final FoodBridgeProperties properties;
    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final FoodListingRepository listingRepository;
    private final ListingAllergenRepository allergenRepository;
    private final ReservationRepository reservationRepository;
    private final PickupRepository pickupRepository;
    private final DonationVerificationRepository verificationRepository;
    private final VerificationSubmissionRepository submissionRepository;
    private final ConfirmationCodeService confirmationCodeService;
    private final PasswordEncoder passwordEncoder;
    private final AreaRepository areaRepository;
    private final VolunteerProfileController volunteerProfileController;
    private final FoodRequestRepository foodRequestRepository;
    private final BusinessProspectRepository prospectRepository;
    private final NeedReportRepository needReportRepository;
    private final NgoFeedbackRepository ngoFeedbackRepository;
    private final Clock clock;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!properties.getSeed().isEnabled()) {
            return;
        }
        if (userRepository.count() > 0) {
            Instant now = clock.instant();
            userRepository.findByEmailIgnoreCase("recipient@foodbridge.local")
                .ifPresent(reporter -> ensureDemoZoneCoverage(reporter, now));
            ensureDemoTestimonials(now);
            return;
        }
        Instant now = clock.instant();

        UserEntity admin = createUser("Platform Admin", "admin@foodbridge.local", "Admin123!", UserRole.ADMIN, now);
        UserEntity donor1 = createUser("Green Bistro Manager", "donor@foodbridge.local", "Donor123!", UserRole.DONOR, now);
        UserEntity donor2 = createUser("FreshMart Coordinator", "freshmart@foodbridge.local", "Donor123!", UserRole.DONOR, now);
        UserEntity recipient1 = createUser("Hope Kitchen Lead", "recipient@foodbridge.local", "Recipient123!", UserRole.RECIPIENT, now);
        UserEntity recipient2 = createUser("City Shelter Coordinator", "shelter@foodbridge.local", "Recipient123!", UserRole.RECIPIENT, now);
        UserEntity volunteer1 = createUser("Alex Driver", "volunteer@foodbridge.local", "Volunteer123!", UserRole.VOLUNTEER, now);

        OrganizationEntity donorOrg1 = createOrg("Green Harvest Bistro", OrganizationType.DONOR_ORG,
            VerificationStatus.APPROVED, "Downtown", "donor@foodbridge.local", now);
        OrganizationEntity donorOrg2 = createOrg("FreshMart Superstore", OrganizationType.DONOR_ORG,
            VerificationStatus.PENDING, "Midtown", "freshmart@foodbridge.local", now);
        OrganizationEntity recOrg1 = createOrg("Hope Community Kitchen", OrganizationType.RECIPIENT_ORG,
            VerificationStatus.APPROVED, "Downtown", "recipient@foodbridge.local", now);
        OrganizationEntity recOrg2 = createOrg("City Night Shelter", OrganizationType.RECIPIENT_ORG,
            VerificationStatus.APPROVED, "Midtown", "shelter@foodbridge.local", now);

        addMember(donorOrg1.getId(), donor1.getId(), now);
        addMember(donorOrg2.getId(), donor2.getId(), now);
        addMember(recOrg1.getId(), recipient1.getId(), now);
        addMember(recOrg2.getId(), recipient2.getId(), now);

        FoodListingEntity urgentListing = createListing(
            donorOrg1.getId(), donor1.getId(),
            "Vegetable Biryani & Lentil Trays", "Prepared Meals",
            new BigDecimal("25.000"), new BigDecimal("5.000"), ListingUnit.PORTION,
            now.minus(1, ChronoUnit.HOURS), now.plus(3, ChronoUnit.HOURS),
            "Keep hot above 60C; consume within 4 hours",
            AllergenStatus.NONE_DECLARED, List.of(),
            ListingStatus.AVAILABLE, "Downtown", "42 Market Street, Downtown",
            "https://images.unsplash.com/photo-1589302168068-964664d93dc0?auto=format&fit=crop&w=900&q=80", now);

        FoodListingEntity bakeryListing = createListing(
            donorOrg1.getId(), donor1.getId(),
            "Wholegrain Bread & Croissant Assortment", "Bakery",
            new BigDecimal("18.500"), BigDecimal.ZERO, ListingUnit.KG,
            now.minus(2, ChronoUnit.HOURS), now.plus(10, ChronoUnit.HOURS),
            "Store in dry cool pantry containers",
            AllergenStatus.DECLARED, List.of("Gluten", "Dairy"),
            ListingStatus.AVAILABLE, "Downtown", "42 Market Street, Downtown",
            "https://images.unsplash.com/photo-1509440159596-0249088772ff?auto=format&fit=crop&w=900&q=80", now);

        FoodListingEntity produceListing = createListing(
            donorOrg1.getId(), donor1.getId(),
            "Seasonal Organic Apples & Oranges", "Fresh Produce",
            new BigDecimal("40.000"), new BigDecimal("15.000"), ListingUnit.KG,
            now.minus(3, ChronoUnit.HOURS), now.plus(20, ChronoUnit.HOURS),
            "Refrigerated crate at 4C",
            AllergenStatus.NONE_DECLARED, List.of(),
            ListingStatus.AVAILABLE, "Midtown", "108 Oak Avenue, Midtown",
            "https://images.unsplash.com/photo-1610832958506-aa56368176cf?auto=format&fit=crop&w=900&q=80", now);

        // Verified historical donation for realistic impact metrics
        ReservationEntity verifiedRes = new ReservationEntity();
        verifiedRes.setListingId(produceListing.getId());
        verifiedRes.setRecipientOrgId(recOrg1.getId());
        verifiedRes.setCreatedByUserId(recipient1.getId());
        verifiedRes.setRequestedQty(new BigDecimal("15.000"));
        verifiedRes.setVerifiedQty(new BigDecimal("15.000"));
        verifiedRes.setStatus(ReservationStatus.VERIFIED);
        verifiedRes.setHoldExpiresAt(now.plus(12, ChronoUnit.HOURS));
        verifiedRes.setConfirmationCodeHash(confirmationCodeService.hmacHex("DEMO99"));
        verifiedRes.setVerifiedAt(now.minus(1, ChronoUnit.HOURS));
        verifiedRes.setCreatedAt(now.minus(5, ChronoUnit.HOURS));
        verifiedRes.setUpdatedAt(now.minus(1, ChronoUnit.HOURS));
        verifiedRes = reservationRepository.save(verifiedRes);

        PickupEntity verifiedPickup = new PickupEntity();
        verifiedPickup.setReservationId(verifiedRes.getId());
        verifiedPickup.setVolunteerId(volunteer1.getId());
        verifiedPickup.setScheduledAt(now.minus(3, ChronoUnit.HOURS));
        verifiedPickup.setProposedBy("RECIPIENT");
        verifiedPickup.setCollectedAt(now.minus(2, ChronoUnit.HOURS));
        verifiedPickup.setStatus(PickupStatus.COLLECTED);
        verifiedPickup.setCreatedAt(now.minus(4, ChronoUnit.HOURS));
        verifiedPickup.setUpdatedAt(now.minus(2, ChronoUnit.HOURS));
        verifiedPickup = pickupRepository.save(verifiedPickup);

        DonationVerificationEntity verification = new DonationVerificationEntity();
        verification.setPickupId(verifiedPickup.getId());
        verification.setVerificationStatus(VerificationPartyStatus.MATCHED);
        verification.setDonorConfirmedQty(new BigDecimal("15.000"));
        verification.setRecipientConfirmedQty(new BigDecimal("15.000"));
        verification.setConfirmedCodeHash(verifiedRes.getConfirmationCodeHash());
        verification.setVerifiedAt(now.minus(1, ChronoUnit.HOURS));
        verification.setCreatedAt(now.minus(2, ChronoUnit.HOURS));
        verification.setUpdatedAt(now.minus(1, ChronoUnit.HOURS));
        verificationRepository.save(verification);

        saveSub(verifiedPickup.getId(), VerificationParty.DONOR, new BigDecimal("15.000"), now.minus(1, ChronoUnit.HOURS));
        saveSub(verifiedPickup.getId(), VerificationParty.RECIPIENT, new BigDecimal("15.000"), now.minus(1, ChronoUnit.HOURS));

        if (areaRepository.count() == 0) {
            AreaEntity downtown = new AreaEntity();
            downtown.setName("Downtown");
            downtown.setRegion("Central");
            downtown.setCity("Vijayawada");
            downtown.setLatitude(new BigDecimal("16.5062000"));
            downtown.setLongitude(new BigDecimal("80.6480000"));
            downtown.setCreatedAt(now);
            areaRepository.save(downtown);

            AreaEntity midtown = new AreaEntity();
            midtown.setName("Midtown");
            midtown.setRegion("East");
            midtown.setCity("Vijayawada");
            midtown.setLatitude(new BigDecimal("16.5151000"));
            midtown.setLongitude(new BigDecimal("80.6650000"));
            midtown.setCreatedAt(now);
            areaRepository.save(midtown);
        }

        volunteerProfileController.getOrCreateProfile(volunteer1.getId());

        FoodRequestEntity req = new FoodRequestEntity();
        req.setRecipientOrgId(recOrg1.getId());
        req.setCreatedByUserId(recipient1.getId());
        req.setAreaName("Downtown");
        req.setTitle("Evening Meal Trays for 80 Guests");
        req.setFoodCategory("Prepared Meals");
        req.setRequiredQty(new BigDecimal("80.000"));
        req.setFulfilledQty(BigDecimal.ZERO);
        req.setUnit(ListingUnit.PORTION);
        req.setPeopleCount(80);
        req.setNeededBy(now.plus(8, ChronoUnit.HOURS));
        req.setDietaryNotes("Vegetarian preferred");
        req.setUrgency(RequestUrgency.HIGH);
        req.setCrossRegionEnabled(true);
        req.setStatus(FoodRequestStatus.OPEN);
        req.setCreatedAt(now);
        req.setUpdatedAt(now);
        foodRequestRepository.save(req);

        BusinessProspectEntity prospect = new BusinessProspectEntity();
        prospect.setName("Spice Garden Catering (Demo Prospect)");
        prospect.setBusinessType("CATERER");
        prospect.setAreaName("Downtown");
        prospect.setAddress("75 MG Road, Downtown");
        prospect.setLatitude(new BigDecimal("16.5085000"));
        prospect.setLongitude(new BigDecimal("80.6512000"));
        prospect.setStatus("PROSPECT");
        prospect.setDiscoveredByUserId(volunteer1.getId());
        prospect.setCreatedAt(now);
        prospect.setUpdatedAt(now);
        prospectRepository.save(prospect);

        ensureDemoZoneCoverage(recipient1, now);
        ensureDemoTestimonials(now);

        // Active pending pickup for Volunteer demo
        ReservationEntity activeRes = new ReservationEntity();
        activeRes.setListingId(urgentListing.getId());
        activeRes.setRecipientOrgId(recOrg2.getId());
        activeRes.setCreatedByUserId(recipient2.getId());
        activeRes.setRequestedQty(new BigDecimal("5.000"));
        activeRes.setStatus(ReservationStatus.PICKUP_CONFIRMED);
        activeRes.setHoldExpiresAt(now.plus(2, ChronoUnit.HOURS));
        activeRes.setConfirmationCodeHash(confirmationCodeService.hmacHex("PICK22"));
        activeRes.setCreatedAt(now.minus(30, ChronoUnit.MINUTES));
        activeRes.setUpdatedAt(now.minus(15, ChronoUnit.MINUTES));
        activeRes = reservationRepository.save(activeRes);

        PickupEntity activePickup = new PickupEntity();
        activePickup.setReservationId(activeRes.getId());
        activePickup.setVolunteerId(volunteer1.getId());
        activePickup.setScheduledAt(now.plus(1, ChronoUnit.HOURS));
        activePickup.setProposedBy("RECIPIENT");
        activePickup.setSlotNotes("Side loading bay near Market Street");
        activePickup.setStatus(PickupStatus.CONFIRMED);
        activePickup.setCreatedAt(now.minus(20, ChronoUnit.MINUTES));
        activePickup.setUpdatedAt(now.minus(15, ChronoUnit.MINUTES));
        pickupRepository.save(activePickup);

        log.info("Seeded FoodBridge demo dataset (adminId={}, urgentListingId={}, bakeryListingId={})",
            admin.getId(), urgentListing.getId(), bakeryListing.getId());
    }

    /**
     * Guarantees that the demo Hunger Map shows all three zone types (Red, Amber, Green)
     * for any default account. Safe to call repeatedly: zones are flagged with a marker
     * in their notes so they are not re-created once the demo coverage has been seeded.
     */
    private void ensureDemoZoneCoverage(UserEntity reporter, Instant now) {
        List<NeedReportEntity> existing = needReportRepository.findAllByOrderByCreatedAtDesc();
        boolean alreadySeeded = existing.stream()
            .anyMatch(r -> r.getNotes() != null && r.getNotes().startsWith("[demo-zone]"));
        if (alreadySeeded) {
            syncDemoZoneLocations(existing);
            return;
        }
        boolean hasRed = existing.stream().anyMatch(r -> "OPEN".equals(r.getStatus())
            && ("HIGH".equals(r.getUrgency()) || "CRITICAL".equals(r.getUrgency())));
        boolean hasAmber = existing.stream().anyMatch(r -> "OPEN".equals(r.getStatus())
            && "MEDIUM".equals(r.getUrgency()));
        boolean hasGreen = existing.stream().anyMatch(r -> "ADDRESSED".equals(r.getStatus()));

        if (!hasRed) {
            saveDemoZone(reporter, "Northside", "16.5320000", "80.6420000",
                65, "Prepared Meals", "HIGH", "OPEN",
                "[demo-zone] High unmet demand in Northside", now);
        }
        if (!hasAmber) {
            saveDemoZone(reporter, "Eastside", "16.5080000", "80.6710000",
                38, "Bakery", "MEDIUM", "OPEN",
                "[demo-zone] Moderate need in Eastside", now);
        }
        if (!hasGreen) {
            saveDemoZone(reporter, "Westside", "16.5020000", "80.6180000",
                52, "Fresh Produce", "LOW", "ADDRESSED",
                "[demo-zone] Need covered by partnered donors in Westside", now);
        }
    }

    private void syncDemoZoneLocations(List<NeedReportEntity> existing) {
        for (NeedReportEntity report : existing) {
            String notes = report.getNotes();
            if (notes == null || !notes.startsWith("[demo-zone]")) {
                continue;
            }
            if (notes.contains("Evening community kitchen demand") || notes.contains("High unmet demand in Northside")) {
                moveDemoZone(report, "Northside", "16.5320000", "80.6420000",
                    "[demo-zone] High unmet demand in Northside");
            } else if (notes.contains("Moderate need around central transit hub") || notes.contains("Moderate need in Eastside")) {
                moveDemoZone(report, "Eastside", "16.5080000", "80.6710000",
                    "[demo-zone] Moderate need in Eastside");
            } else if (notes.contains("Need covered by partnered donors")) {
                moveDemoZone(report, "Westside", "16.5020000", "80.6180000",
                    "[demo-zone] Need covered by partnered donors in Westside");
            }
        }
    }

    /**
     * Seeds public homepage testimonials from dedicated demo NGO partner organizations.
     * Idempotent: existing organizations, users, and feedback records are reused by natural keys,
     * and the demo recipient accounts (recipient@ / shelter@) stay free to submit their own feedback.
     */
    private void ensureDemoTestimonials(Instant now) {
        List<DemoTestimonial> demoTesimonials = List.of(
            new DemoTestimonial("Annapurna Community Kitchen", "annapurna-kitchen@foodbridge.local",
                "Annapurna Kitchen Lead", 5, 2,
                "FoodBridge transformed our evening meal service. We now receive fresh produce and bakery items daily, and the pickup reminders mean nothing goes to waste."),
            new DemoTestimonial("Seva Meal Trust", "seva-meals@foodbridge.local",
                "Seva Meal Coordinator", 5, 5,
                "The two-party handover verification gives our volunteers real confidence. Every rescue is traceable, and our donors appreciate the transparency."),
            new DemoTestimonial("Little Lanterns Food Bank", "little-lanterns@foodbridge.local",
                "Little Lanterns Coordinator", 4, 9,
                "We love how easy it is to reserve surplus near our shelter. The allergen disclosures help us plan safe meals for the children we serve."),
            new DemoTestimonial("Riverbend Night Shelter", "riverbend-shelter@foodbridge.local",
                "Riverbend Shelter Lead", 5, 13,
                "Before FoodBridge, coordinating late-night food donations was phone call chaos. Now our team sees live listings and confirmed pickup slots in one place."),
            new DemoTestimonial("Nourish Collective", "nourish-collective@foodbridge.local",
                "Nourish Collective Manager", 4, 19,
                "The food request board helped us find donors for specific dietary needs. Pickup scheduling could be even more flexible on weekends, but the platform is a huge win."),
            new DemoTestimonial("Green Plate Foundation", "green-plate@foodbridge.local",
                "Green Plate Program Lead", 3, 26,
                "Good experience overall and the impact reports are useful for our grant applications. We would like more filtering options for large-volume listings.")
        );

        int created = 0;
        for (DemoTestimonial item : demoTesimonials) {
            UserEntity user = userRepository.findByEmailIgnoreCase(item.email()).orElse(null);
            if (user == null) {
                user = createUser(item.userName(), item.email(), "Recipient123!", UserRole.RECIPIENT, now);
            }
            OrganizationEntity org = organizationRepository.findFirstByNameIgnoreCase(item.ngoName()).orElse(null);
            if (org == null) {
                org = createOrg(item.ngoName(), OrganizationType.RECIPIENT_ORG,
                    VerificationStatus.APPROVED, "Downtown", item.email(), now);
                addMember(org.getId(), user.getId(), now);
            } else if (!memberRepository.existsByIdOrgIdAndIdUserId(org.getId(), user.getId())) {
                addMember(org.getId(), user.getId(), now);
            }
            if (ngoFeedbackRepository.findByOrganizationId(org.getId()).isPresent()) {
                continue;
            }
            Instant submittedAt = now.minus(item.daysAgo(), ChronoUnit.DAYS);
            NgoFeedback feedback = new NgoFeedback();
            feedback.setOrganizationId(org.getId());
            feedback.setSubmittedBy(user.getId());
            feedback.setRating(item.rating());
            feedback.setFeedback(item.feedback());
            feedback.setPublicConsent(true);
            feedback.setCreatedAt(submittedAt);
            feedback.setUpdatedAt(submittedAt);
            ngoFeedbackRepository.save(feedback);
            created++;
        }
        if (created > 0) {
            log.info("Seeded {} demo NGO testimonials for the homepage", created);
        }
    }

    private record DemoTestimonial(String ngoName, String email, String userName, int rating,
                                   int daysAgo, String feedback) {
    }

    private void moveDemoZone(NeedReportEntity report, String areaName, String latitude, String longitude, String notes) {
        report.setAreaName(areaName);
        report.setLatitude(new BigDecimal(latitude));
        report.setLongitude(new BigDecimal(longitude));
        report.setNotes(notes);
        needReportRepository.save(report);
    }

    private void saveDemoZone(UserEntity reporter, String areaName, String latitude, String longitude,
                              int people, String category, String urgency, String status, String notes, Instant now) {
        NeedReportEntity report = new NeedReportEntity();
        report.setReportedByUserId(reporter.getId());
        report.setAreaName(areaName);
        report.setLatitude(new BigDecimal(latitude));
        report.setLongitude(new BigDecimal(longitude));
        report.setEstimatedPeople(people);
        report.setFoodCategory(category);
        report.setUrgency(urgency);
        report.setNotes(notes);
        report.setStatus(status);
        report.setCreatedAt(now);
        report.setUpdatedAt(now);
        needReportRepository.save(report);
    }

    private UserEntity createUser(String name, String email, String password, UserRole role, Instant now) {
        UserEntity u = new UserEntity();
        u.setName(name);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(password));
        u.setRole(role);
        u.setStatus(UserStatus.ACTIVE);
        u.setCreatedAt(now);
        u.setUpdatedAt(now);
        return userRepository.save(u);
    }

    private OrganizationEntity createOrg(String name, OrganizationType type, VerificationStatus status,
                                         String area, String contact, Instant now) {
        OrganizationEntity o = new OrganizationEntity();
        o.setName(name);
        o.setType(type);
        o.setVerificationStatus(status);
        o.setServiceArea(area);
        o.setContact(contact);
        o.setCreatedAt(now);
        o.setUpdatedAt(now);
        return organizationRepository.save(o);
    }

    private void addMember(Long orgId, Long userId, Instant now) {
        OrganizationMemberEntity m = new OrganizationMemberEntity();
        m.setId(new OrganizationMemberId(orgId, userId));
        m.setMembershipRole(MembershipRole.OWNER);
        m.setCreatedAt(now);
        memberRepository.save(m);
    }

    private FoodListingEntity createListing(Long donorOrgId, Long userId, String title, String category,
                                            BigDecimal qty, BigDecimal reservedQty, ListingUnit unit,
                                            Instant preparedAt, Instant expiryAt, String storageNotes,
                                            AllergenStatus allergenStatus, List<String> allergens,
                                            ListingStatus status, String area, String address, String photoUrl, Instant now) {
        FoodListingEntity l = new FoodListingEntity();
        l.setDonorOrgId(donorOrgId);
        l.setCreatedByUserId(userId);
        l.setTitle(title);
        l.setCategory(category);
        l.setQuantity(qty);
        l.setReservedQty(reservedQty);
        l.setUnit(unit);
        l.setPreparedAt(preparedAt);
        l.setExpiryAt(expiryAt);
        l.setStorageNotes(storageNotes);
        l.setAllergenStatus(allergenStatus);
        l.setStatus(status);
        l.setPickupArea(area);
        l.setPickupAddress(address);
        l.setPhotoUrl(photoUrl);
        l.setAttestedByUserId(userId);
        l.setAttestedAt(now);
        l.setAttestationVersion("2026-v1");
        l.setPublishedAt(now.minus(4, ChronoUnit.HOURS));
        l.setCreatedAt(now.minus(4, ChronoUnit.HOURS));
        l.setUpdatedAt(now.minus(4, ChronoUnit.HOURS));
        l = listingRepository.save(l);
        for (String a : allergens) {
            allergenRepository.save(new ListingAllergenEntity(new ListingAllergenId(l.getId(), a)));
        }
        return l;
    }

    private void saveSub(Long pickupId, VerificationParty party, BigDecimal qty, Instant at) {
        VerificationSubmissionEntity s = new VerificationSubmissionEntity();
        s.setId(new VerificationSubmissionId(pickupId, party));
        s.setConfirmedQty(qty);
        s.setSubmittedAt(at);
        submissionRepository.save(s);
    }
}

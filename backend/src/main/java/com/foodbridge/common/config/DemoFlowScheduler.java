package com.foodbridge.common.config;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.foodbridge.auth.User;
import com.foodbridge.auth.UserRepository;
import com.foodbridge.listing.AllergenStatus;
import com.foodbridge.listing.FoodListing;
import com.foodbridge.listing.FoodListingRepository;
import com.foodbridge.listing.FoodUnit;
import com.foodbridge.notification.AuditService;
import com.foodbridge.organization.OrganizationRepository;
import com.foodbridge.pickup.Pickup;
import com.foodbridge.pickup.PickupRepository;
import com.foodbridge.reservation.Reservation;
import com.foodbridge.reservation.ReservationRepository;
import com.foodbridge.reservation.ReservationStatus;

@Component
@Profile("dev")
public class DemoFlowScheduler {
    private static final String DEMO_PREFIX = "[DEMO]";
    private static final int MAX_ACTIVE_ORDERS = 3;
    private static final List<String[]> ACCOUNTS = List.of(
        new String[] {"donor@foodbridge.org", "recipient@foodbridge.org"},
        new String[] {"donor2@foodbridge.org", "recipient2@foodbridge.org"},
        new String[] {"donor3@foodbridge.org", "recipient3@foodbridge.org"},
        new String[] {"donor4@foodbridge.org", "recipient4@foodbridge.org"},
        new String[] {"donor5@foodbridge.org", "recipient@foodbridge.org"}
    );

    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final FoodListingRepository listingRepository;
    private final ReservationRepository reservationRepository;
    private final PickupRepository pickupRepository;
    private final AuditService auditService;
    private final Clock clock;
    private final AtomicInteger scenarioIndex = new AtomicInteger();

    public DemoFlowScheduler(
        UserRepository userRepository,
        OrganizationRepository organizationRepository,
        FoodListingRepository listingRepository,
        ReservationRepository reservationRepository,
        PickupRepository pickupRepository,
        AuditService auditService,
        Clock clock
    ) {
        this.userRepository = userRepository;
        this.organizationRepository = organizationRepository;
        this.listingRepository = listingRepository;
        this.reservationRepository = reservationRepository;
        this.pickupRepository = pickupRepository;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${app.demo.flow-interval-ms:20000}")
    @Transactional
    public void advanceDemoWorkflow() {
        var activeReservations = reservationRepository.findDemoReservationsInStatuses(
            DEMO_PREFIX,
            List.of(ReservationStatus.RESERVED, ReservationStatus.PICKUP_CONFIRMED, ReservationStatus.COLLECTED)
        );
        int activeCount = activeReservations.size();
        for (Reservation reservation : activeReservations) {
            advance(reservation);
        }
        if (activeCount < MAX_ACTIVE_ORDERS) {
            createDemoOrder();
        }
    }

    private void advance(Reservation reservation) {
        var now = clock.instant();
        ReservationStatus before = reservation.getStatus();
        switch (before) {
            case RESERVED -> {
                reservation.confirmPickupSlot(now.plus(Duration.ofMinutes(15)), now);
                reservationRepository.save(reservation);
                var volunteer = userRepository.findByEmailIgnoreCase("volunteer@foodbridge.org")
                    .orElseThrow(() -> new IllegalStateException("Demo volunteer account is missing"));
                pickupRepository.save(new Pickup(
                    reservation.getId(), volunteer.getId(), now.plus(Duration.ofMinutes(15)), "PROPOSED", now));
            }
            case PICKUP_CONFIRMED -> {
                pickupRepository.findByReservationId(reservation.getId()).ifPresent(pickup -> {
                    if ("PROPOSED".equals(pickup.getStatus())) {
                        var volunteer = userRepository.findByEmailIgnoreCase("volunteer@foodbridge.org")
                            .orElseThrow(() -> new IllegalStateException("Demo volunteer account is missing"));
                        pickup.assign(volunteer.getId(), now);
                        pickupRepository.save(pickup);
                    } else if ("CONFIRMED".equals(pickup.getStatus())) {
                        pickup.startTransit(now);
                        pickupRepository.save(pickup);
                    } else if ("IN_TRANSIT".equals(pickup.getStatus())) {
                        pickup.markCollected(now);
                        reservation.markCollected(now);
                        reservationRepository.save(reservation);
                        pickupRepository.save(pickup);
                    }
                });
            }
            case COLLECTED -> {
                reservation.markVerified(reservation.getRequestedQty(), now);
                reservationRepository.save(reservation);
            }
            default -> { }
        }
        ReservationStatus after = reservation.getStatus();
        if (after != before) {
            auditService.record("RESERVATION", reservation.getId(), reservation.getCreatedByUserId(),
                "DEMO_STATUS_ADVANCED", before.name(), after.name(), "Automatic development demo workflow");
        }
    }

    private void createDemoOrder() {
        String[] emails = ACCOUNTS.get(Math.floorMod(scenarioIndex.getAndIncrement(), ACCOUNTS.size()));
        User donor = findUser(emails[0]);
        User recipient = findUser(emails[1]);
        var donorOrg = organizationRepository.findById(donor.getOrganizationId())
            .orElseThrow(() -> new IllegalStateException("Demo donor organization is missing"));
        var now = clock.instant();
        FoodListing listing = new FoodListing(
            donorOrg.getId(), donor.getId(),
            DEMO_PREFIX + " Live pickup " + now.toEpochMilli(),
            "Prepared meals",
            new BigDecimal("24.000"),
            FoodUnit.PORTION,
            now.minus(Duration.ofMinutes(30)),
            now.plus(Duration.ofHours(4)),
            "Automatically generated development demo listing",
            AllergenStatus.NONE_DECLARED,
            null,
            donorOrg.getServiceArea(),
            "Vijayawada",
            donorOrg.getServiceArea(),
            null,
            true,
            now
        );
        listing.publish(true, now);
        listing.reserve(new BigDecimal("6.000"), now);
        listing = listingRepository.save(listing);
        Reservation reservation = reservationRepository.save(new Reservation(
            listing.getId(),
            recipient.getOrganizationId(),
            recipient.getId(),
            new BigDecimal("6.000"),
            now.plus(Duration.ofMinutes(30)),
            now
        ));
        auditService.record("RESERVATION", reservation.getId(), donor.getId(),
            "DEMO_ORDER_CREATED", null, reservation.getStatus().name(),
            "Automatic development demo order");
    }

    private User findUser(String email) {
        return userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new IllegalStateException("Demo account is missing: " + email));
    }

}

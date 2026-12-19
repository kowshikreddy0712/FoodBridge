package com.foodbridge.common.config;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;

import com.foodbridge.auth.User;
import com.foodbridge.auth.UserRepository;
import com.foodbridge.listing.AllergenStatus;
import com.foodbridge.listing.FoodListing;
import com.foodbridge.listing.FoodListingRepository;
import com.foodbridge.listing.FoodUnit;
import com.foodbridge.organization.Organization;
import com.foodbridge.organization.OrganizationRepository;
import com.foodbridge.pickup.Pickup;
import com.foodbridge.pickup.PickupRepository;
import com.foodbridge.reservation.Reservation;
import com.foodbridge.reservation.ReservationRepository;
import com.foodbridge.reservation.ReservationStatus;

@Configuration
@Profile("dev")
public class DemoFlowSeeder {
    private static final String DEMO_PREFIX = "[DEMO]";

    @Bean
    @Order(2)
    CommandLineRunner seedDemoWorkflow(
        UserRepository userRepository,
        OrganizationRepository organizationRepository,
        FoodListingRepository listingRepository,
        ReservationRepository reservationRepository,
        PickupRepository pickupRepository,
        Clock clock
    ) {
        return args -> {
            if (listingRepository.existsByTitleStartingWith(DEMO_PREFIX)) {
                return;
            }

            var volunteer = userRepository.findByEmailIgnoreCase("volunteer@foodbridge.org")
                .orElseThrow(() -> new IllegalStateException("Demo volunteer account was not initialized"));
            Instant now = clock.instant();
            List<DemoOrder> scenarios = List.of(
                new DemoOrder("donor@foodbridge.org", "recipient@foodbridge.org", "Awaiting pickup", ReservationStatus.RESERVED),
                new DemoOrder("donor2@foodbridge.org", "recipient2@foodbridge.org", "Pickup scheduled", ReservationStatus.PICKUP_CONFIRMED),
                new DemoOrder("donor3@foodbridge.org", "recipient3@foodbridge.org", "Collected, awaiting verification", ReservationStatus.COLLECTED),
                new DemoOrder("donor4@foodbridge.org", "recipient4@foodbridge.org", "Completed delivery", ReservationStatus.VERIFIED),
                new DemoOrder("donor5@foodbridge.org", "recipient@foodbridge.org", "Cancelled reservation", ReservationStatus.CANCELLED)
            );
            for (DemoOrder scenario : scenarios) {
                User donor = findUser(userRepository, scenario.donorEmail());
                User recipient = findUser(userRepository, scenario.recipientEmail());
                Instant createdAt = switch (scenario.status()) {
                    case RESERVED -> now;
                    case PICKUP_CONFIRMED -> now.minus(Duration.ofMinutes(20));
                    case COLLECTED -> now.minus(Duration.ofHours(2));
                    case VERIFIED -> now.minus(Duration.ofDays(1));
                    case CANCELLED -> now.minus(Duration.ofDays(2));
                    default -> now;
                };
                Organization donorOrg = organizationRepository.findById(donor.getOrganizationId())
                    .orElseThrow(() -> new IllegalStateException("Demo donor organization not found"));
                seedScenario(
                    scenario, donor, recipient, donorOrg, volunteer, createdAt, now,
                    listingRepository, reservationRepository, pickupRepository
                );
            }
        };
    }

    static void seedScenario(
        DemoOrder scenario,
        User donor,
        User recipient,
        Organization donorOrg,
        User volunteer,
        Instant createdAt,
        Instant now,
        FoodListingRepository listingRepository,
        ReservationRepository reservationRepository,
        PickupRepository pickupRepository
    ) {
        FoodListing listing = new FoodListing(
            donorOrg.getId(),
            donor.getId(),
            DEMO_PREFIX + " " + scenario.label(),
            "Community meal",
            new BigDecimal("40.000"),
            FoodUnit.PORTION,
            createdAt.minus(Duration.ofHours(1)),
            now.plus(Duration.ofHours(6)),
            "Simulated demo food listing",
            AllergenStatus.NONE_DECLARED,
            null,
            donorOrg.getServiceArea(),
            "Vijayawada",
            donorOrg.getServiceArea(),
            null,
            true,
            createdAt
        );
        listing.publish(true, now);
        listing.reserve(new BigDecimal("10.000"), now);
        listing = listingRepository.save(listing);

        Reservation reservation = reservationRepository.save(new Reservation(
            listing.getId(),
            recipient.getOrganizationId(),
            recipient.getId(),
            new BigDecimal("10.000"),
            createdAt.plus(Duration.ofMinutes(30)),
            createdAt,
            createdAt
        ));

        switch (scenario.status()) {
            case RESERVED -> { }
            case PICKUP_CONFIRMED -> {
                reservation.confirmPickupSlot(createdAt.plus(Duration.ofMinutes(40)), createdAt);
                reservationRepository.save(reservation);
                pickupRepository.save(new Pickup(
                    reservation.getId(), volunteer.getId(), createdAt.plus(Duration.ofMinutes(40)), "PROPOSED", createdAt));
            }
            case COLLECTED, VERIFIED -> {
                reservation.confirmPickupSlot(createdAt.minus(Duration.ofMinutes(20)), createdAt.minus(Duration.ofMinutes(20)));
                reservation.markCollected(createdAt.minus(Duration.ofMinutes(5)));
                if (scenario.status() == ReservationStatus.VERIFIED) {
                    reservation.markVerified(new BigDecimal("10.000"), createdAt);
                }
                reservationRepository.save(reservation);
                Pickup pickup = new Pickup(
                    reservation.getId(), volunteer.getId(), createdAt.minus(Duration.ofMinutes(20)), "CONFIRMED", createdAt);
                pickup.startTransit(createdAt.minus(Duration.ofMinutes(10)));
                pickup.markCollected(createdAt.minus(Duration.ofMinutes(5)));
                pickupRepository.save(pickup);
            }
            case CANCELLED -> {
                reservation.cancel(createdAt);
                reservationRepository.save(reservation);
                listing.releaseReservation(new BigDecimal("10.000"), now);
                listingRepository.save(listing);
            }
            default -> throw new IllegalArgumentException("Unsupported demo reservation state: " + scenario.status());
        }
    }

    private static User findUser(UserRepository userRepository, String email) {
        return userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new IllegalStateException("Demo account was not initialized: " + email));
    }

    record DemoOrder(String donorEmail, String recipientEmail, String label, ReservationStatus status) {}
}

package com.foodbridge.notification;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import com.foodbridge.common.audit.DomainEventWriter;
import com.foodbridge.listing.FoodListingEntity;
import com.foodbridge.listing.FoodListingRepository;
import com.foodbridge.listing.ListingStatus;
import com.foodbridge.organization.OrganizationMemberRepository;
import com.foodbridge.reservation.ReservationEntity;
import com.foodbridge.reservation.ReservationRepository;
import com.foodbridge.reservation.ReservationStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExpiryScheduler {
    private final FoodListingRepository listingRepository;
    private final ReservationRepository reservationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final DomainEventWriter domainEventWriter;
    private final OutboxWriter outboxWriter;
    private final Clock clock;

    @Scheduled(fixedDelay = 30000)
    @SchedulerLock(name = "expiry_scheduler", lockAtMostFor = "4m", lockAtLeastFor = "5s")
    @Transactional
    public void runScheduled() {
        processExpirations();
    }

    @Transactional
    public ExpiryRunSummary processExpirations() {
        Instant now = clock.instant();
        int expiredListings = 0;
        int expiredHolds = 0;

        List<FoodListingEntity> dueListings = listingRepository
            .findByStatusAndExpiryAtLessThanEqual(ListingStatus.AVAILABLE, now);
        for (FoodListingEntity candidate : dueListings) {
            FoodListingEntity listing = listingRepository.findByIdForUpdate(candidate.getId()).orElse(null);
            if (listing == null || listing.getStatus() != ListingStatus.AVAILABLE
                || listing.getExpiryAt().isAfter(now)) {
                continue;
            }
            listing.setStatus(ListingStatus.EXPIRED);
            listing.setExpiredAt(now);
            listing.setUpdatedAt(now);
            listingRepository.save(listing);
            expiredListings++;

            domainEventWriter.record("LISTING", String.valueOf(listing.getId()), null,
                ListingStatus.AVAILABLE.name(), ListingStatus.EXPIRED.name(),
                Map.of("unreservedQty", listing.getAvailableQty()));

            List<Long> donorUsers = memberRepository.findByIdOrgId(listing.getDonorOrgId()).stream()
                .map(m -> m.getId().getUserId())
                .toList();
            outboxWriter.enqueue(
                "LISTING_EXPIRED:" + listing.getId(),
                "LISTING_EXPIRED",
                donorUsers,
                "Surplus listing expired",
                "\"" + listing.getTitle() + "\" reached its pickup deadline and was marked EXPIRED.",
                Map.of("listingId", listing.getId(), "unreservedQty", listing.getAvailableQty())
            );

            List<ReservationEntity> unconfirmed = reservationRepository.findByListingIdAndStatusIn(
                listing.getId(), List.of(ReservationStatus.RESERVED));
            for (ReservationEntity res : unconfirmed) {
                res.setStatus(ReservationStatus.EXPIRED);
                res.setUpdatedAt(now);
                reservationRepository.save(res);
                domainEventWriter.record("RESERVATION", String.valueOf(res.getId()), null,
                    ReservationStatus.RESERVED.name(), ReservationStatus.EXPIRED.name(),
                    Map.of("reason", "LISTING_EXPIRED"));
            }
        }

        List<ReservationEntity> dueHolds = reservationRepository
            .findByStatusAndHoldExpiresAtLessThanEqual(ReservationStatus.RESERVED, now);
        for (ReservationEntity hold : dueHolds) {
            FoodListingEntity listing = listingRepository.findByIdForUpdate(hold.getListingId()).orElse(null);
            if (hold.getStatus() != ReservationStatus.RESERVED) {
                continue;
            }
            hold.setStatus(ReservationStatus.EXPIRED);
            hold.setUpdatedAt(now);
            reservationRepository.save(hold);
            expiredHolds++;

            if (listing != null && listing.getStatus() == ListingStatus.AVAILABLE) {
                BigDecimal nextReserved = listing.getReservedQty().subtract(hold.getRequestedQty());
                listing.setReservedQty(nextReserved.max(BigDecimal.ZERO));
                listing.setUpdatedAt(now);
                listingRepository.save(listing);
            }

            domainEventWriter.record("RESERVATION", String.valueOf(hold.getId()), null,
                ReservationStatus.RESERVED.name(), ReservationStatus.EXPIRED.name(),
                Map.of("reason", "HOLD_EXPIRED"));

            List<Long> recipientUsers = memberRepository.findByIdOrgId(hold.getRecipientOrgId()).stream()
                .map(m -> m.getId().getUserId())
                .toList();
            outboxWriter.enqueue(
                "HOLD_EXPIRED:" + hold.getId(),
                "RESERVATION_HOLD_EXPIRED",
                recipientUsers,
                "Reservation hold expired",
                "Reservation #" + hold.getId() + " expired because no pickup slot was confirmed before the hold window.",
                Map.of("reservationId", hold.getId(), "listingId", hold.getListingId())
            );
        }

        if (expiredListings > 0 || expiredHolds > 0) {
            log.info("ExpiryScheduler processed expiredListings={} expiredHolds={}",
                expiredListings, expiredHolds);
        }
        return new ExpiryRunSummary(expiredListings, expiredHolds);
    }

    public record ExpiryRunSummary(int expiredListings, int expiredHolds) {}
}

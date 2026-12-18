package com.foodbridge.listing;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ListingExpiryScheduler {
    private static final Logger log = LoggerFactory.getLogger(ListingExpiryScheduler.class);

    private final FoodListingRepository listingRepository;
    private final Clock clock;

    public ListingExpiryScheduler(FoodListingRepository listingRepository, Clock clock) {
        this.listingRepository = listingRepository;
        this.clock = clock;
    }

    @Scheduled(fixedRate = 60000) // Runs every 60 seconds
    @Transactional
    public void processExpiredListings() {
        Instant now = clock.instant();
        List<FoodListing> expiredListings = listingRepository.findByStatusAndExpiryAtBefore(ListingStatus.AVAILABLE, now);

        if (!expiredListings.isEmpty()) {
            for (FoodListing listing : expiredListings) {
                if (listing.getReservedQty() == null || listing.getReservedQty().compareTo(java.math.BigDecimal.ZERO) == 0) {
                    listing.markExpired(now);
                    log.info("Scheduled cron job marked listing ID {} as EXPIRED due to deadline passed at {}", listing.getId(), now);
                }
            }
            listingRepository.saveAll(expiredListings);
        }
    }
}

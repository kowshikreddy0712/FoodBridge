package com.foodbridge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import com.fasterxml.jackson.databind.JsonNode;
import com.foodbridge.auth.UserEntity;
import com.foodbridge.auth.UserRepository;
import com.foodbridge.auth.UserRole;
import com.foodbridge.auth.UserStatus;
import com.foodbridge.listing.AllergenStatus;
import com.foodbridge.listing.FoodListingEntity;
import com.foodbridge.listing.FoodListingRepository;
import com.foodbridge.listing.ListingStatus;
import com.foodbridge.listing.ListingUnit;
import com.foodbridge.notification.ExpiryScheduler;
import com.foodbridge.notification.NotificationOutboxRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MvcResult;

class ReservationConcurrencyAndExpiryIntegrationTest extends AbstractMySqlIntegrationTest {
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private FoodListingRepository listingRepository;

    @Autowired
    private ExpiryScheduler expiryScheduler;

    @Autowired
    private NotificationOutboxRepository outboxRepository;

    @Test
    void concurrentReservationsPreventOverAllocationAndIdempotencyWorks() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        UserEntity admin = new UserEntity();
        admin.setName("Conc Admin");
        admin.setEmail("conc-admin-" + suffix + "@example.com");
        admin.setPasswordHash(passwordEncoder.encode("Admin123!"));
        admin.setRole(UserRole.ADMIN);
        admin.setStatus(UserStatus.ACTIVE);
        admin.setCreatedAt(Instant.now());
        admin.setUpdatedAt(Instant.now());
        userRepository.save(admin);

        String adminToken = objectMapper.readTree(mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", admin.getEmail(),
                    "password", "Admin123!"
                ))))
            .andReturn().getResponse().getContentAsString()).get("accessToken").asText();

        JsonNode donor = registerOrgUser("Donor C", "conc-donor-" + suffix + "@example.com", "DONOR", "Donor C " + suffix);
        JsonNode rec1 = registerOrgUser("Rec 1", "conc-rec1-" + suffix + "@example.com", "RECIPIENT", "Rec 1 " + suffix);
        JsonNode rec2 = registerOrgUser("Rec 2", "conc-rec2-" + suffix + "@example.com", "RECIPIENT", "Rec 2 " + suffix);

        for (JsonNode node : List.of(donor, rec1, rec2)) {
            long orgId = node.get("organization").get("id").asLong();
            mockMvc.perform(patch("/api/organizations/" + orgId + "/verification")
                    .header("Authorization", "Bearer " + adminToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(Map.of("verificationStatus", "APPROVED"))))
                .andExpect(status().isOk());
        }

        String donorToken = donor.get("accessToken").asText();
        String rec1Token = rec1.get("accessToken").asText();
        String rec2Token = rec2.get("accessToken").asText();

        Instant now = Instant.now();
        String listingJson = mockMvc.perform(post("/api/listings")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.ofEntries(
                    Map.entry("title", "Limited Rice " + suffix),
                    Map.entry("category", "Grains"),
                    Map.entry("quantity", 10.0),
                    Map.entry("unit", "KG"),
                    Map.entry("preparedAt", now.minus(1, ChronoUnit.HOURS).toString()),
                    Map.entry("expiryAt", now.plus(5, ChronoUnit.HOURS).toString()),
                    Map.entry("storageNotes", "Sealed bags"),
                    Map.entry("allergenStatus", "NONE_DECLARED"),
                    Map.entry("pickupArea", "Downtown"),
                    Map.entry("pickupAddress", "5 River Rd"),
                    Map.entry("attestationAccepted", true),
                    Map.entry("publish", true)
                ))))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long listingId = objectMapper.readTree(listingJson).get("id").asLong();

        // Two recipients race for 6 KG each out of 10 KG
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);

        Future<Integer> f1 = pool.submit(() -> {
            ready.countDown();
            go.await();
            MvcResult res = mockMvc.perform(post("/api/listings/" + listingId + "/reservations")
                    .header("Authorization", "Bearer " + rec1Token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(Map.of("requestedQty", 6))))
                .andReturn();
            return res.getResponse().getStatus();
        });

        Future<Integer> f2 = pool.submit(() -> {
            ready.countDown();
            go.await();
            MvcResult res = mockMvc.perform(post("/api/listings/" + listingId + "/reservations")
                    .header("Authorization", "Bearer " + rec2Token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(Map.of("requestedQty", 6))))
                .andReturn();
            return res.getResponse().getStatus();
        });

        ready.await();
        go.countDown();

        List<Integer> statuses = List.of(f1.get(), f2.get());
        pool.shutdown();

        assertThat(statuses).containsExactlyInAnyOrder(201, 409);

        FoodListingEntity updated = listingRepository.findById(listingId).orElseThrow();
        assertThat(updated.getReservedQty()).isEqualByComparingTo("6.000");

        // Idempotency key: same payload returns 201, different payload returns 409
        String idemKey = "key-" + suffix;
        String first = mockMvc.perform(post("/api/listings/" + listingId + "/reservations")
                .header("Authorization", "Bearer " + rec2Token)
                .header("Idempotency-Key", idemKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("requestedQty", 2))))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();

        String replay = mockMvc.perform(post("/api/listings/" + listingId + "/reservations")
                .header("Authorization", "Bearer " + rec2Token)
                .header("Idempotency-Key", idemKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("requestedQty", 2))))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();

        assertThat(objectMapper.readTree(replay).get("id").asLong())
            .isEqualTo(objectMapper.readTree(first).get("id").asLong());

        mockMvc.perform(post("/api/listings/" + listingId + "/reservations")
                .header("Authorization", "Bearer " + rec2Token)
                .header("Idempotency-Key", idemKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("requestedQty", 3))))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("IDEMPOTENCY_CONFLICT"));
    }

    @Test
    void expirySchedulerMarksOverdueListingExpiredWithoutDuplicateAlerts() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        JsonNode donor = registerOrgUser("Donor Exp", "exp-donor-" + suffix + "@example.com", "DONOR", "Donor Exp " + suffix);
        long donorOrgId = donor.get("organization").get("id").asLong();
        long donorUserId = donor.get("user").get("id").asLong();

        Instant now = Instant.now();
        FoodListingEntity pastListing = new FoodListingEntity();
        pastListing.setDonorOrgId(donorOrgId);
        pastListing.setCreatedByUserId(donorUserId);
        pastListing.setTitle("Expired Salad " + suffix);
        pastListing.setCategory("Produce");
        pastListing.setQuantity(new BigDecimal("14.000"));
        pastListing.setReservedQty(BigDecimal.ZERO);
        pastListing.setUnit(ListingUnit.KG);
        pastListing.setPreparedAt(now.minus(5, ChronoUnit.HOURS));
        pastListing.setExpiryAt(now.minus(5, ChronoUnit.MINUTES));
        pastListing.setStorageNotes("Chilled");
        pastListing.setAllergenStatus(AllergenStatus.NONE_DECLARED);
        pastListing.setStatus(ListingStatus.AVAILABLE);
        pastListing.setPickupArea("Downtown");
        pastListing.setPickupAddress("99 Elm St");
        pastListing.setPublishedAt(now.minus(4, ChronoUnit.HOURS));
        pastListing.setCreatedAt(now.minus(4, ChronoUnit.HOURS));
        pastListing.setUpdatedAt(now.minus(4, ChronoUnit.HOURS));
        pastListing = listingRepository.save(pastListing);

        ExpiryScheduler.ExpiryRunSummary firstRun = expiryScheduler.processExpirations();
        assertThat(firstRun.expiredListings()).isGreaterThanOrEqualTo(1);

        FoodListingEntity reloaded = listingRepository.findById(pastListing.getId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(ListingStatus.EXPIRED);
        assertThat(outboxRepository.existsByDedupeKey("LISTING_EXPIRED:" + pastListing.getId())).isTrue();

        long countBefore = outboxRepository.count();
        expiryScheduler.processExpirations();
        assertThat(outboxRepository.count()).isEqualTo(countBefore);
    }

    private JsonNode registerOrgUser(String name, String email, String role, String orgName) throws Exception {
        String resp = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "name", name,
                    "email", email,
                    "password", "Password123!",
                    "role", role,
                    "organizationName", orgName,
                    "serviceArea", "Downtown",
                    "contact", email
                ))))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(resp);
    }
}

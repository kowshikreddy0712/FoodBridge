package com.foodbridge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import com.foodbridge.auth.UserEntity;
import com.foodbridge.auth.UserRepository;
import com.foodbridge.auth.UserRole;
import com.foodbridge.auth.UserStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;

class FoodBridgeWorkflowIntegrationTest extends AbstractMySqlIntegrationTest {
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String createAdminAndLogin(String suffix) throws Exception {
        String email = "wf-admin-" + suffix + "@example.com";
        UserEntity admin = new UserEntity();
        admin.setName("Workflow Admin");
        admin.setEmail(email);
        admin.setPasswordHash(passwordEncoder.encode("Admin123!"));
        admin.setRole(UserRole.ADMIN);
        admin.setStatus(UserStatus.ACTIVE);
        admin.setCreatedAt(Instant.now());
        admin.setUpdatedAt(Instant.now());
        userRepository.save(admin);

        String resp = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", email,
                    "password", "Admin123!"
                ))))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(resp).get("accessToken").asText();
    }

    private JsonNode registerUser(String name, String email, String role, String orgName, String area) throws Exception {
        Map<String, Object> body = orgName != null
            ? Map.of(
                "name", name,
                "email", email,
                "password", "Password123!",
                "role", role,
                "organizationName", orgName,
                "serviceArea", area,
                "contact", email)
            : Map.of(
                "name", name,
                "email", email,
                "password", "Password123!",
                "role", role);

        String resp = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(resp);
    }

    @Test
    void fullPositiveWorkflowEndToEndAndImpactReport() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String adminToken = createAdminAndLogin(suffix);

        JsonNode donor = registerUser("Donor " + suffix, "wf-donor-" + suffix + "@example.com",
            "DONOR", "Bistro " + suffix, "Downtown");
        String donorToken = donor.get("accessToken").asText();
        long donorOrgId = donor.get("organization").get("id").asLong();

        JsonNode recipient = registerUser("Recipient " + suffix, "wf-rec-" + suffix + "@example.com",
            "RECIPIENT", "Kitchen " + suffix, "Downtown");
        String recipientToken = recipient.get("accessToken").asText();
        long recipientOrgId = recipient.get("organization").get("id").asLong();

        JsonNode volunteer = registerUser("Volunteer " + suffix, "wf-vol-" + suffix + "@example.com",
            "VOLUNTEER", null, null);
        String volunteerToken = volunteer.get("accessToken").asText();
        long volunteerId = volunteer.get("user").get("id").asLong();

        JsonNode otherVolunteer = registerUser("Other Vol " + suffix, "wf-vol2-" + suffix + "@example.com",
            "VOLUNTEER", null, null);
        String otherVolunteerToken = otherVolunteer.get("accessToken").asText();

        // Unapproved donor cannot create listing (403)
        Instant now = Instant.now();
        mockMvc.perform(post("/api/listings")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.ofEntries(
                    Map.entry("title", "Blocked Listing"),
                    Map.entry("category", "Bakery"),
                    Map.entry("quantity", 10),
                    Map.entry("unit", "KG"),
                    Map.entry("preparedAt", now.minus(1, ChronoUnit.HOURS).toString()),
                    Map.entry("expiryAt", now.plus(6, ChronoUnit.HOURS).toString()),
                    Map.entry("storageNotes", "Dry cool"),
                    Map.entry("allergenStatus", "NONE_DECLARED"),
                    Map.entry("pickupArea", "Downtown"),
                    Map.entry("pickupAddress", "10 Main St"),
                    Map.entry("attestationAccepted", true),
                    Map.entry("publish", true)
                ))))
            .andExpect(status().isForbidden());

        // Admin approves both organizations
        for (long orgId : List.of(donorOrgId, recipientOrgId)) {
            mockMvc.perform(patch("/api/organizations/" + orgId + "/verification")
                    .header("Authorization", "Bearer " + adminToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(Map.of("verificationStatus", "APPROVED"))))
                .andExpect(status().isOk());
        }

        // Validation: missing safety fields / past expiry fails
        mockMvc.perform(post("/api/listings")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "title", "Past Expiry",
                    "category", "Bakery",
                    "quantity", 10,
                    "unit", "KG",
                    "expiryAt", now.minus(1, ChronoUnit.HOURS).toString(),
                    "allergenStatus", "NONE_DECLARED",
                    "publish", true
                ))))
            .andExpect(status().isUnprocessableEntity());

        // Donor creates & publishes valid listing
        String listingResp = mockMvc.perform(post("/api/listings")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.ofEntries(
                    Map.entry("title", "Fresh Soup " + suffix),
                    Map.entry("category", "Prepared Meals"),
                    Map.entry("quantity", 20.0),
                    Map.entry("unit", "PORTION"),
                    Map.entry("preparedAt", now.minus(30, ChronoUnit.MINUTES).toString()),
                    Map.entry("expiryAt", now.plus(5, ChronoUnit.HOURS).toString()),
                    Map.entry("storageNotes", "Keep hot above 60C"),
                    Map.entry("allergenStatus", "DECLARED"),
                    Map.entry("allergens", List.of("Celery")),
                    Map.entry("pickupArea", "Downtown"),
                    Map.entry("pickupAddress", "10 Main St"),
                    Map.entry("attestationAccepted", true),
                    Map.entry("publish", true)
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("AVAILABLE"))
            .andExpect(jsonPath("$.availableQty").value(20.0))
            .andReturn().getResponse().getContentAsString();
        long listingId = objectMapper.readTree(listingResp).get("id").asLong();

        // Recipient searches with allergen exclusion
        mockMvc.perform(get("/api/listings")
                .header("Authorization", "Bearer " + recipientToken)
                .param("excludeAllergens", "Celery")
                .param("q", suffix))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(get("/api/listings")
                .header("Authorization", "Bearer " + recipientToken)
                .param("area", "Downtown")
                .param("q", suffix))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1));

        // Recipient reserves 12 PORTIONs
        String resResp = mockMvc.perform(post("/api/listings/" + listingId + "/reservations")
                .header("Authorization", "Bearer " + recipientToken)
                .header("Idempotency-Key", "idem-" + suffix)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("requestedQty", 12))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("RESERVED"))
            .andExpect(jsonPath("$.confirmationCode").isNotEmpty())
            .andReturn().getResponse().getContentAsString();
        JsonNode resNode = objectMapper.readTree(resResp);
        long reservationId = resNode.get("id").asLong();
        String confirmationCode = resNode.get("confirmationCode").asText();

        // Recipient proposes pickup slot
        String slotTime = now.plus(2, ChronoUnit.HOURS).toString();
        String pickupResp = mockMvc.perform(patch("/api/reservations/" + reservationId + "/pickup-slot")
                .header("Authorization", "Bearer " + recipientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "scheduledAt", slotTime,
                    "action", "PROPOSE",
                    "notes", "Rear loading dock"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("PROPOSED"))
            .andReturn().getResponse().getContentAsString();
        long pickupId = objectMapper.readTree(pickupResp).get("id").asLong();

        // Donor confirms pickup slot and assigns volunteer
        mockMvc.perform(patch("/api/reservations/" + reservationId + "/pickup-slot")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "action", "CONFIRM",
                    "volunteerId", volunteerId
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CONFIRMED"))
            .andExpect(jsonPath("$.volunteerId").value(volunteerId));

        // Unassigned volunteer cannot see pickup (404)
        mockMvc.perform(get("/api/pickups/" + pickupId)
                .header("Authorization", "Bearer " + otherVolunteerToken))
            .andExpect(status().isNotFound());

        // Assigned volunteer accepts and confirms collection
        mockMvc.perform(post("/api/pickups/" + pickupId + "/accept")
                .header("Authorization", "Bearer " + volunteerToken))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/pickups/" + pickupId + "/confirm-collection")
                .header("Authorization", "Bearer " + volunteerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("notes", "Loaded in insulated crates"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("COLLECTED"));

        // Upload valid PNG evidence
        byte[] pngBytes = new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        MockMultipartFile pngFile = new MockMultipartFile("file", "handover.png", "image/png", pngBytes);
        mockMvc.perform(multipart("/api/pickups/" + pickupId + "/evidence")
                .file(pngFile)
                .header("Authorization", "Bearer " + volunteerToken))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.mediaType").value("image/png"));

        // Recipient verifies 12 PORTIONs
        mockMvc.perform(post("/api/pickups/" + pickupId + "/verify")
                .header("Authorization", "Bearer " + recipientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("confirmedQty", 12))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.verificationStatus").value("AWAITING_DONOR"));

        // Donor verifies 12 PORTIONs with confirmation code
        mockMvc.perform(post("/api/pickups/" + pickupId + "/verify")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "confirmedQty", 12,
                    "confirmationCode", confirmationCode
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.verificationStatus").value("MATCHED"))
            .andExpect(jsonPath("$.reservationStatus").value("VERIFIED"));

        // Volunteer cannot access impact report (403)
        mockMvc.perform(get("/api/reports/impact")
                .header("Authorization", "Bearer " + volunteerToken))
            .andExpect(status().isForbidden());

        // Donor impact report reflects 20 listed and 12 verified
        String reportJson = mockMvc.perform(get("/api/reports/impact")
                .header("Authorization", "Bearer " + donorToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.summary.verifiedDonationsCount").value(1))
            .andReturn().getResponse().getContentAsString();
        JsonNode report = objectMapper.readTree(reportJson);
        JsonNode portionUnit = report.get("byUnit").get(0);
        assertThat(new BigDecimal(portionUnit.get("listedQty").asText())).isEqualByComparingTo("20");
        assertThat(new BigDecimal(portionUnit.get("verifiedQty").asText())).isEqualByComparingTo("12");

        // CSV export succeeds
        mockMvc.perform(get("/api/reports/impact/export")
                .header("Authorization", "Bearer " + donorToken)
                .param("format", "csv"))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Type", org.hamcrest.Matchers.containsString("text/csv")));
    }

    @Test
    void verificationDiscrepancyAndConfirmationCodeLockout() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String adminToken = createAdminAndLogin(suffix);

        JsonNode donor = registerUser("Donor D " + suffix, "disc-donor-" + suffix + "@example.com",
            "DONOR", "Bistro D " + suffix, "Midtown");
        String donorToken = donor.get("accessToken").asText();
        long donorOrgId = donor.get("organization").get("id").asLong();

        JsonNode recipient = registerUser("Rec D " + suffix, "disc-rec-" + suffix + "@example.com",
            "RECIPIENT", "Kitchen D " + suffix, "Midtown");
        String recipientToken = recipient.get("accessToken").asText();
        long recipientOrgId = recipient.get("organization").get("id").asLong();

        for (long orgId : List.of(donorOrgId, recipientOrgId)) {
            mockMvc.perform(patch("/api/organizations/" + orgId + "/verification")
                    .header("Authorization", "Bearer " + adminToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(Map.of("verificationStatus", "APPROVED"))))
                .andExpect(status().isOk());
        }

        Instant now = Instant.now();
        String listingResp = mockMvc.perform(post("/api/listings")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.ofEntries(
                    Map.entry("title", "Discrepancy Bread " + suffix),
                    Map.entry("category", "Bakery"),
                    Map.entry("quantity", 10),
                    Map.entry("unit", "KG"),
                    Map.entry("preparedAt", now.minus(1, ChronoUnit.HOURS).toString()),
                    Map.entry("expiryAt", now.plus(6, ChronoUnit.HOURS).toString()),
                    Map.entry("storageNotes", "Dry storage"),
                    Map.entry("allergenStatus", "NONE_DECLARED"),
                    Map.entry("pickupArea", "Midtown"),
                    Map.entry("pickupAddress", "20 Oak Ave"),
                    Map.entry("attestationAccepted", true),
                    Map.entry("publish", true)
                ))))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long listingId = objectMapper.readTree(listingResp).get("id").asLong();

        String resResp = mockMvc.perform(post("/api/listings/" + listingId + "/reservations")
                .header("Authorization", "Bearer " + recipientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("requestedQty", 10))))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        JsonNode resNode = objectMapper.readTree(resResp);
        long reservationId = resNode.get("id").asLong();
        String confirmationCode = resNode.get("confirmationCode").asText();

        String pickupResp = mockMvc.perform(patch("/api/reservations/" + reservationId + "/pickup-slot")
                .header("Authorization", "Bearer " + recipientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "scheduledAt", now.plus(2, ChronoUnit.HOURS).toString(),
                    "action", "PROPOSE"
                ))))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        long pickupId = objectMapper.readTree(pickupResp).get("id").asLong();

        mockMvc.perform(patch("/api/reservations/" + reservationId + "/pickup-slot")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("action", "CONFIRM"))))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/pickups/" + pickupId + "/confirm-collection")
                .header("Authorization", "Bearer " + donorToken))
            .andExpect(status().isOk());

        // Recipient confirms 8 KG
        mockMvc.perform(post("/api/pickups/" + pickupId + "/verify")
                .header("Authorization", "Bearer " + recipientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("confirmedQty", 8))))
            .andExpect(status().isOk());

        // Donor mismatches with 10 KG without discrepancy note -> 422
        mockMvc.perform(post("/api/pickups/" + pickupId + "/verify")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "confirmedQty", 10,
                    "confirmationCode", confirmationCode
                ))))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.code").value("DISCREPANCY_NOTE_REQUIRED"));

        // Donor mismatches with discrepancy note -> MISMATCHED & DISPUTED
        mockMvc.perform(post("/api/pickups/" + pickupId + "/verify")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "confirmedQty", 10,
                    "confirmationCode", confirmationCode,
                    "discrepancyNote", "2 KG damaged in transit"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.verificationStatus").value("MISMATCHED"))
            .andExpect(jsonPath("$.reservationStatus").value("DISPUTED"));

        // Impact report shows 0 verified and 1 disputed
        mockMvc.perform(get("/api/reports/impact")
                .header("Authorization", "Bearer " + donorToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.summary.verifiedDonationsCount").value(0))
            .andExpect(jsonPath("$.summary.disputedDonationsCount").value(1))
            .andExpect(jsonPath("$.discrepancies[0].discrepancyNote").value("2 KG damaged in transit"));

        // 5 invalid confirmation code attempts lock donor verification
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/pickups/" + pickupId + "/verify")
                    .header("Authorization", "Bearer " + donorToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(Map.of(
                        "confirmedQty", 8,
                        "confirmationCode", "WRONG1"
                    ))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_CONFIRMATION_CODE"));
        }

        mockMvc.perform(post("/api/pickups/" + pickupId + "/verify")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "confirmedQty", 8,
                    "confirmationCode", confirmationCode
                ))))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.code").value("VERIFICATION_CODE_LOCKED"));
    }
}

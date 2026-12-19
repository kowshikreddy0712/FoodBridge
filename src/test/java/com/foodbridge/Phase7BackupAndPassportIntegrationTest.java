package com.foodbridge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class Phase7BackupAndPassportIntegrationTest extends AbstractMySqlIntegrationTest {

    @Test
    void backupVolunteerReassignmentCustodyTransferAndDigitalFoodPassportWorkEndToEnd() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        JsonNode donor = registerAndSelfVerify("Donor P7 " + suffix, "p7-donor-" + suffix + "@example.com",
            "DONOR", "Donor Org " + suffix);
        String donorToken = donor.get("accessToken").asText();

        JsonNode rec = registerAndSelfVerify("Rec P7 " + suffix, "p7-rec-" + suffix + "@example.com",
            "RECIPIENT", "Rec Org " + suffix);
        String recToken = rec.get("accessToken").asText();

        JsonNode vol1 = registerSimple("Vol1 P7 " + suffix, "p7-vol1-" + suffix + "@example.com", "VOLUNTEER");
        String vol1Token = vol1.get("accessToken").asText();
        long vol1Id = vol1.get("user").get("id").asLong();

        JsonNode vol2 = registerSimple("Vol2 P7 " + suffix, "p7-vol2-" + suffix + "@example.com", "VOLUNTEER");
        String vol2Token = vol2.get("accessToken").asText();
        long vol2Id = vol2.get("user").get("id").asLong();

        JsonNode vol3 = registerSimple("Vol3 P7 " + suffix, "p7-vol3-" + suffix + "@example.com", "VOLUNTEER");
        String vol3Token = vol3.get("accessToken").asText();

        Instant now = Instant.now();
        String secretAddress = "99 Private Backdoor Lane " + suffix;
        String listingResp = mockMvc.perform(post("/api/listings")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.ofEntries(
                    Map.entry("title", "Passport Rice " + suffix),
                    Map.entry("category", "Prepared Meals"),
                    Map.entry("quantity", 30),
                    Map.entry("unit", "PORTION"),
                    Map.entry("preparedAt", now.minus(20, ChronoUnit.MINUTES).toString()),
                    Map.entry("expiryAt", now.plus(6, ChronoUnit.HOURS).toString()),
                    Map.entry("storageNotes", "Insulated containers at 65C"),
                    Map.entry("allergenStatus", "NONE_DECLARED"),
                    Map.entry("pickupArea", "Central"),
                    Map.entry("pickupAddress", secretAddress),
                    Map.entry("attestationAccepted", true),
                    Map.entry("publish", true)
                ))))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long listingId = objectMapper.readTree(listingResp).get("id").asLong();

        String resResp = mockMvc.perform(post("/api/listings/" + listingId + "/reservations")
                .header("Authorization", "Bearer " + recToken)
                .header("Idempotency-Key", "p7-res-" + suffix)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "requestedQty", 15
                ))))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        JsonNode reservationNode = objectMapper.readTree(resResp);
        long reservationId = reservationNode.get("id").asLong();
        String confirmationCode = reservationNode.get("confirmationCode").asText();

        mockMvc.perform(patch("/api/reservations/" + reservationId + "/pickup-slot")
                .header("Authorization", "Bearer " + recToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "scheduledAt", now.plus(45, ChronoUnit.MINUTES).toString(),
                    "action", "PROPOSE"
                ))))
            .andExpect(status().isOk());

        mockMvc.perform(patch("/api/reservations/" + reservationId + "/pickup-slot")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "action", "CONFIRM",
                    "volunteerId", vol1Id
                ))))
            .andExpect(status().isOk());

        String pickupsResp = mockMvc.perform(get("/api/pickups")
                .header("Authorization", "Bearer " + vol1Token))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        long pickupId = objectMapper.readTree(pickupsResp).get(0).get("id").asLong();

        // Volunteer 1 cancels assignment -> queued for backup rescue
        mockMvc.perform(post("/api/pickups/" + pickupId + "/cancel-assignment")
                .header("Authorization", "Bearer " + vol1Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("reason", "Flat tire"))))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/pickups/backup-opportunities")
                .header("Authorization", "Bearer " + vol2Token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[?(@.id == " + pickupId + ")]").exists());

        // Volunteer 2 claims atomically
        mockMvc.perform(post("/api/pickups/" + pickupId + "/claim-backup")
                .header("Authorization", "Bearer " + vol2Token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.volunteerId").value(vol2Id));

        // Volunteer 3 racing to claim the same backup gets 409 Conflict
        mockMvc.perform(post("/api/pickups/" + pickupId + "/claim-backup")
                .header("Authorization", "Bearer " + vol3Token))
            .andExpect(status().isConflict());

        // Volunteer 2 collects the food
        mockMvc.perform(post("/api/pickups/" + pickupId + "/confirm-collection")
                .header("Authorization", "Bearer " + vol2Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("notes", "Picked up safely"))))
            .andExpect(status().isOk());

        // Cannot cancel assignment after collection (409)
        mockMvc.perform(post("/api/pickups/" + pickupId + "/cancel-assignment")
                .header("Authorization", "Bearer " + vol2Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("reason", "Late cancel"))))
            .andExpect(status().isConflict());

        // Must use authorized custody transfer instead
        mockMvc.perform(post("/api/pickups/" + pickupId + "/custody-transfer")
                .header("Authorization", "Bearer " + vol2Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "toVolunteerUserId", vol1Id,
                    "reason", "Handover at transit hub"
                ))))
            .andExpect(status().is2xxSuccessful());

        // Digital Food Passport & QR SVG + Privacy Verification
        String passportLinkResp = mockMvc.perform(get("/api/listings/" + listingId + "/passport")
                .header("Authorization", "Bearer " + recToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.reference").isNotEmpty())
            .andReturn().getResponse().getContentAsString();
        String passportRef = objectMapper.readTree(passportLinkResp).get("reference").asText();

        String passportBody = mockMvc.perform(get("/api/food-passports/" + passportRef)
                .header("Authorization", "Bearer " + recToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.foodName").value("Passport Rice " + suffix))
            .andExpect(jsonPath("$.approximateArea").value("Central"))
            .andExpect(jsonPath("$.disclaimer").value(
                "This passport provides recorded traceability information. It does not independently certify food safety."))
            .andExpect(jsonPath("$.custodyHistory.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(3)))
            .andReturn().getResponse().getContentAsString();

        assertThat(passportBody).doesNotContain(secretAddress);
        assertThat(passportBody).doesNotContain(confirmationCode);

        String qrSvg = mockMvc.perform(get("/api/food-passports/" + passportRef + "/qr")
                .header("Authorization", "Bearer " + recToken))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith("image/svg+xml"))
            .andReturn().getResponse().getContentAsString();

        assertThat(qrSvg).contains("<svg");
    }

    private JsonNode registerSimple(String name, String email, String role) throws Exception {
        String resp = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "name", name,
                    "email", email,
                    "password", "Password123!",
                    "role", role
                ))))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(resp);
    }

    private JsonNode registerAndSelfVerify(String name, String email, String role, String orgName) throws Exception {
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
        JsonNode node = objectMapper.readTree(resp);
        String token = node.get("accessToken").asText();

        mockMvc.perform(post("/api/organizations/me/verify")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "serviceArea", "Downtown",
                    "contact", email,
                    "complianceAttested", true
                ))))
            .andExpect(status().isOk());
        return node;
    }
}

package com.foodbridge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class Phase6RouteOptimizationIntegrationTest extends AbstractMySqlIntegrationTest {

    @Test
    void volunteerOnlyRouteOptimizationEnforcesPickupBeforeDeliveryAndAccessControl() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        JsonNode donor = registerAndSelfVerify("Donor R " + suffix, "p6-donor-" + suffix + "@example.com",
            "DONOR", "Donor R " + suffix);
        String donorToken = donor.get("accessToken").asText();

        JsonNode rec = registerAndSelfVerify("Rec R " + suffix, "p6-rec-" + suffix + "@example.com",
            "RECIPIENT", "Rec R " + suffix);
        String recToken = rec.get("accessToken").asText();

        JsonNode vol = registerSimple("Vol R " + suffix, "p6-vol-" + suffix + "@example.com", "VOLUNTEER");
        String volToken = vol.get("accessToken").asText();
        long volId = vol.get("user").get("id").asLong();

        JsonNode otherVol = registerSimple("Vol2 R " + suffix, "p6-vol2-" + suffix + "@example.com", "VOLUNTEER");
        String otherVolToken = otherVol.get("accessToken").asText();

        // Donor & Recipient cannot access volunteer route optimizer (403)
        mockMvc.perform(post("/api/volunteers/me/routes/optimize")
                .header("Authorization", "Bearer " + donorToken))
            .andExpect(status().isForbidden());

        Instant now = Instant.now();
        String listingResp = mockMvc.perform(post("/api/listings")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.ofEntries(
                    Map.entry("title", "Route Meal " + suffix),
                    Map.entry("category", "Prepared Meals"),
                    Map.entry("quantity", 20),
                    Map.entry("unit", "PORTION"),
                    Map.entry("preparedAt", now.minus(30, ChronoUnit.MINUTES).toString()),
                    Map.entry("expiryAt", now.plus(6, ChronoUnit.HOURS).toString()),
                    Map.entry("storageNotes", "Hot crates"),
                    Map.entry("allergenStatus", "NONE_DECLARED"),
                    Map.entry("pickupArea", "Downtown"),
                    Map.entry("pickupAddress", "15 Main St"),
                    Map.entry("attestationAccepted", true),
                    Map.entry("publish", true)
                ))))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long listingId = objectMapper.readTree(listingResp).get("id").asLong();

        String resResp = mockMvc.perform(post("/api/listings/" + listingId + "/reservations")
                .header("Authorization", "Bearer " + recToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("requestedQty", 10))))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long resId = objectMapper.readTree(resResp).get("id").asLong();

        mockMvc.perform(patch("/api/reservations/" + resId + "/pickup-slot")
                .header("Authorization", "Bearer " + recToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "scheduledAt", now.plus(2, ChronoUnit.HOURS).toString(),
                    "action", "PROPOSE"
                ))))
            .andExpect(status().isOk());

        mockMvc.perform(patch("/api/reservations/" + resId + "/pickup-slot")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "action", "CONFIRM",
                    "volunteerId", volId
                ))))
            .andExpect(status().isOk());

        String routeResp = mockMvc.perform(post("/api/volunteers/me/routes/optimize")
                .header("Authorization", "Bearer " + volToken))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.routingProvider").value("STRAIGHT_LINE_FALLBACK"))
            .andExpect(jsonPath("$.estimatedOnly").value(true))
            .andReturn().getResponse().getContentAsString();

        JsonNode route = objectMapper.readTree(routeResp);
        long routeId = route.get("id").asLong();
        JsonNode stops = route.get("stops");
        assertThat(stops.size()).isEqualTo(2);
        assertThat(stops.get(0).get("stopType").asText()).isEqualTo("PICKUP");
        assertThat(stops.get(1).get("stopType").asText()).isEqualTo("DELIVERY");

        // Another volunteer cannot view this route (404)
        mockMvc.perform(get("/api/volunteers/me/routes/" + routeId)
                .header("Authorization", "Bearer " + otherVolToken))
            .andExpect(status().isNotFound());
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

package com.foodbridge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class Phase2DemandAvailabilityIntegrationTest extends AbstractMySqlIntegrationTest {

    @Test
    void overnightAvailabilityFeasibilityAndIntelligentSplitting() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        JsonNode donor = registerAndSelfVerify("Donor P2 " + suffix, "p2-donor-" + suffix + "@example.com",
            "DONOR", "P2 Caterer " + suffix);
        String donorToken = donor.get("accessToken").asText();

        JsonNode recA = registerAndSelfVerify("NGO A " + suffix, "p2-reca-" + suffix + "@example.com",
            "RECIPIENT", "NGO A " + suffix);
        String recAToken = recA.get("accessToken").asText();
        long recAOrgId = recA.get("organization").get("id").asLong();

        JsonNode recB = registerAndSelfVerify("NGO B " + suffix, "p2-recb-" + suffix + "@example.com",
            "RECIPIENT", "NGO B " + suffix);
        String recBToken = recB.get("accessToken").asText();
        long recBOrgId = recB.get("organization").get("id").asLong();

        // Configure overnight receiving windows (00:00 - 23:59 UTC every day) for NGO A and NGO B
        List<Map<String, Object>> openAllDay = java.util.stream.IntStream.rangeClosed(1, 7)
            .mapToObj(dow -> Map.<String, Object>of(
                "dayOfWeek", dow,
                "openTime", "00:00",
                "closeTime", "23:59",
                "closesNextDay", false,
                "nightReceivingAvailable", true,
                "maxReceivingCapacity", 300,
                "availableCapacity", 300,
                "capacityUnit", "PORTION"
            ))
            .toList();

        mockMvc.perform(put("/api/organizations/me/availability")
                .header("Authorization", "Bearer " + recAToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(openAllDay)))
            .andExpect(status().isOk());

        mockMvc.perform(put("/api/organizations/me/availability")
                .header("Authorization", "Bearer " + recBToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(openAllDay)))
            .andExpect(status().isOk());

        // NGO A requests 100 PORTIONs, NGO B requests 250 PORTIONs
        Instant neededBy = Instant.now().plus(12, ChronoUnit.HOURS);
        mockMvc.perform(post("/api/requests")
                .header("Authorization", "Bearer " + recAToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "title", "Split Need A " + suffix,
                    "foodCategory", "Prepared Meals",
                    "requiredQty", 100,
                    "unit", "PORTION",
                    "neededBy", neededBy.toString(),
                    "urgency", "HIGH"
                ))))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/requests")
                .header("Authorization", "Bearer " + recBToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "title", "Split Need B " + suffix,
                    "foodCategory", "Prepared Meals",
                    "requiredQty", 250,
                    "unit", "PORTION",
                    "neededBy", neededBy.toString(),
                    "urgency", "CRITICAL"
                ))))
            .andExpect(status().isCreated());

        // Donor publishes 500 PORTIONs
        Instant now = Instant.now();
        String listingJson = mockMvc.perform(post("/api/listings")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.ofEntries(
                    Map.entry("title", "Wedding Surplus " + suffix),
                    Map.entry("category", "Prepared Meals"),
                    Map.entry("quantity", 500),
                    Map.entry("unit", "PORTION"),
                    Map.entry("preparedAt", now.minus(30, ChronoUnit.MINUTES).toString()),
                    Map.entry("expiryAt", now.plus(10, ChronoUnit.HOURS).toString()),
                    Map.entry("storageNotes", "Hot chafing trays above 60C"),
                    Map.entry("allergenStatus", "NONE_DECLARED"),
                    Map.entry("pickupArea", "Downtown"),
                    Map.entry("pickupAddress", "1 Convention Hall"),
                    Map.entry("attestationAccepted", true),
                    Map.entry("publish", true)
                ))))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long listingId = objectMapper.readTree(listingJson).get("id").asLong();

        // Allocation recommendations split across NGO B (250) and NGO A (100)
        String splitJson = mockMvc.perform(get("/api/listings/" + listingId + "/allocation-recommendations")
                .header("Authorization", "Bearer " + donorToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.recommendations").isArray())
            .andReturn().getResponse().getContentAsString();
        JsonNode split = objectMapper.readTree(splitJson);
        assertThat(split.get("recommendations").size()).isGreaterThanOrEqualTo(2);

        // Feasibility endpoint: FEASIBLE for open NGO A
        mockMvc.perform(post("/api/rescue/feasibility")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "listingId", listingId,
                    "recipientOrgId", recAOrgId
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("FEASIBLE"));

        // Mark NGO A closed today -> Feasibility becomes INFEASIBLE
        LocalDate todayUtc = LocalDate.now(ZoneOffset.UTC);
        mockMvc.perform(post("/api/organizations/me/availability/overrides")
                .header("Authorization", "Bearer " + recAToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "overrideDate", todayUtc.toString(),
                    "closed", true,
                    "reason", "Temporary maintenance"
                ))))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/rescue/feasibility")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "listingId", listingId,
                    "recipientOrgId", recAOrgId
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("INFEASIBLE"));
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

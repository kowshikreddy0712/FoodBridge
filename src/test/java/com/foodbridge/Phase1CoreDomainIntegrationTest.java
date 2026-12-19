package com.foodbridge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class Phase1CoreDomainIntegrationTest extends AbstractMySqlIntegrationTest {

    @Test
    void foodRequestOfferAcceptanceAndHungerNeedReportFlow() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        JsonNode donor = registerAndSelfVerify("Donor P1 " + suffix, "p1-donor-" + suffix + "@example.com",
            "DONOR", "P1 Bistro " + suffix);
        String donorToken = donor.get("accessToken").asText();

        JsonNode recipient = registerAndSelfVerify("Recipient P1 " + suffix, "p1-rec-" + suffix + "@example.com",
            "RECIPIENT", "P1 Kitchen " + suffix);
        String recipientToken = recipient.get("accessToken").asText();

        // Recipient creates a food request
        String reqResp = mockMvc.perform(post("/api/requests")
                .header("Authorization", "Bearer " + recipientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.ofEntries(
                    Map.entry("title", "Dinner Trays " + suffix),
                    Map.entry("foodCategory", "Prepared Meals"),
                    Map.entry("requiredQty", 50),
                    Map.entry("unit", "PORTION"),
                    Map.entry("peopleCount", 50),
                    Map.entry("neededBy", Instant.now().plus(6, ChronoUnit.HOURS).toString()),
                    Map.entry("urgency", "HIGH"),
                    Map.entry("areaName", "Downtown"),
                    Map.entry("crossRegionEnabled", false)
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("OPEN"))
            .andReturn().getResponse().getContentAsString();
        long requestId = objectMapper.readTree(reqResp).get("id").asLong();

        // Escalate cross-region
        mockMvc.perform(post("/api/requests/" + requestId + "/escalate-cross-region")
                .header("Authorization", "Bearer " + recipientToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.crossRegionEnabled").value(true));

        // Donor submits partial offer for 30 PORTIONs
        String offerResp = mockMvc.perform(post("/api/requests/" + requestId + "/offers")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "offeredQty", 30,
                    "notes", "Ready by 8 PM"
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("PENDING"))
            .andReturn().getResponse().getContentAsString();
        long offerId = objectMapper.readTree(offerResp).get("id").asLong();

        // Recipient accepts offer -> creates reservation & updates fulfilledQty to 30
        mockMvc.perform(post("/api/requests/" + requestId + "/offers/" + offerId + "/accept")
                .header("Authorization", "Bearer " + recipientToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("PARTIALLY_FULFILLED"))
            .andExpect(jsonPath("$.fulfilledQty").value(30.0))
            .andExpect(jsonPath("$.remainingQty").value(20.0))
            .andExpect(jsonPath("$.offers[0].reservationId").isNumber());

        // Recipient reports hunger need
        mockMvc.perform(post("/api/need-reports")
                .header("Authorization", "Bearer " + recipientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "areaName", "Downtown",
                    "latitude", 16.5062,
                    "longitude", 80.6480,
                    "estimatedPeople", 40,
                    "foodCategory", "Prepared Meals",
                    "urgency", "HIGH"
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("OPEN"));

        mockMvc.perform(get("/api/need-reports")
                .header("Authorization", "Bearer " + recipientToken))
            .andExpect(status().isOk());
    }

    @Test
    void volunteerIdentityCodeAndSourcingVisitWithStockListing() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        // Ensure at least one approved donor exists for stock anchoring
        registerAndSelfVerify("Sponsor " + suffix, "p1-sponsor-" + suffix + "@example.com",
            "DONOR", "Sponsor Bakery " + suffix);

        String volResp = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "name", "Vol P1 " + suffix,
                    "email", "p1-vol-" + suffix + "@example.com",
                    "password", "Password123!",
                    "role", "VOLUNTEER"
                ))))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        String volToken = objectMapper.readTree(volResp).get("accessToken").asText();

        String profileJson = mockMvc.perform(get("/api/volunteers/me/profile")
                .header("Authorization", "Bearer " + volToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.identityCode").isNotEmpty())
            .andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(profileJson).get("identityCode").asText()).startsWith("FB-VOL-");

        mockMvc.perform(put("/api/volunteers/me/profile")
                .header("Authorization", "Bearer " + volToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "serviceArea", "Midtown",
                    "vehicleType", "Scooter",
                    "maxCapacityKg", 20.0,
                    "nightRescueAvailable", true
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.nightRescueAvailable").value(true));

        String prospectJson = mockMvc.perform(post("/api/sourcing/prospects")
                .header("Authorization", "Bearer " + volToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "name", "Corner Bakery " + suffix,
                    "businessType", "BAKERY",
                    "areaName", "Midtown",
                    "address", "12 Baker St"
                ))))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long prospectId = objectMapper.readTree(prospectJson).get("id").asLong();

        mockMvc.perform(post("/api/sourcing/visits")
                .header("Authorization", "Bearer " + volToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.ofEntries(
                    Map.entry("prospectId", prospectId),
                    Map.entry("outcome", "SURPLUS_COLLECTED"),
                    Map.entry("feedback", "Collected 12 loaves of bread before closing"),
                    Map.entry("collectedQty", 12),
                    Map.entry("collectedUnit", "PIECE"),
                    Map.entry("publishStockListing", true),
                    Map.entry("stockTitle", "Fresh Bakery Loaves " + suffix),
                    Map.entry("foodCategory", "Bakery"),
                    Map.entry("expiryAt", Instant.now().plus(5, ChronoUnit.HOURS).toString()),
                    Map.entry("storageNotes", "Dry sealed bags"),
                    Map.entry("pickupArea", "Midtown"),
                    Map.entry("pickupAddress", "12 Baker St")
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.stockListingId").isNumber());

        mockMvc.perform(get("/api/sourcing/stock")
                .header("Authorization", "Bearer " + volToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].sourceType").value("VOLUNTEER_STOCK"));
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

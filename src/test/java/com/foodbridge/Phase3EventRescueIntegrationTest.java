package com.foodbridge;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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

class Phase3EventRescueIntegrationTest extends AbstractMySqlIntegrationTest {

    @Test
    void marriageEventRescueLifecycleAndDuplicateListingPrevention() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String resp = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "name", "Wedding Organizer " + suffix,
                    "email", "p3-donor-" + suffix + "@example.com",
                    "password", "Password123!",
                    "role", "DONOR",
                    "organizationName", "Grand Events " + suffix,
                    "serviceArea", "Downtown",
                    "contact", "p3-donor-" + suffix + "@example.com"
                ))))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        String donorToken = objectMapper.readTree(resp).get("accessToken").asText();

        mockMvc.perform(post("/api/organizations/me/verify")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "serviceArea", "Downtown",
                    "contact", "+1-555-0300",
                    "complianceAttested", true
                ))))
            .andExpect(status().isOk());

        Instant now = Instant.now();
        String eventJson = mockMvc.perform(post("/api/events")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.ofEntries(
                    Map.entry("eventName", "Marriage Reception " + suffix),
                    Map.entry("category", "MARRIAGE"),
                    Map.entry("venueName", "Royal Convention Hall"),
                    Map.entry("areaName", "Downtown"),
                    Map.entry("address", "55 Palace Ave"),
                    Map.entry("startTime", now.plus(1, ChronoUnit.HOURS).toString()),
                    Map.entry("endTime", now.plus(5, ChronoUnit.HOURS).toString()),
                    Map.entry("expectedGuests", 250),
                    Map.entry("preparedQty", 550),
                    Map.entry("unit", "PORTION"),
                    Map.entry("foodCategories", "Prepared Meals"),
                    Map.entry("storageFacilities", "Hot holding trays")
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.estimatedSurplusQty").value(300.0))
            .andExpect(jsonPath("$.confirmedSurplusQty").isEmpty())
            .andReturn().getResponse().getContentAsString();
        long eventId = objectMapper.readTree(eventJson).get("id").asLong();

        // Confirm 300 actual portions
        mockMvc.perform(post("/api/events/" + eventId + "/confirm-surplus")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("confirmedSurplusQty", 300))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("SURPLUS_CONFIRMED"))
            .andExpect(jsonPath("$.confirmedSurplusQty").value(300.0));

        // Publish without attestation -> 400
        mockMvc.perform(post("/api/events/" + eventId + "/publish-listing")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "preparedAt", now.minus(30, ChronoUnit.MINUTES).toString(),
                    "expiryAt", now.plus(6, ChronoUnit.HOURS).toString(),
                    "storageNotes", "Keep hot above 60C",
                    "allergenStatus", "NONE_DECLARED",
                    "attestationAccepted", false
                ))))
            .andExpect(status().isBadRequest());

        // Publish with mandatory safety fields -> 200
        String listedJson = mockMvc.perform(post("/api/events/" + eventId + "/publish-listing")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "preparedAt", now.minus(30, ChronoUnit.MINUTES).toString(),
                    "expiryAt", now.plus(6, ChronoUnit.HOURS).toString(),
                    "storageNotes", "Keep hot above 60C",
                    "allergenStatus", "NONE_DECLARED",
                    "attestationAccepted", true
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("LISTED"))
            .andExpect(jsonPath("$.linkedListingId").isNumber())
            .andReturn().getResponse().getContentAsString();
        long listingId = objectMapper.readTree(listedJson).get("linkedListingId").asLong();

        mockMvc.perform(get("/api/listings/" + listingId)
                .header("Authorization", "Bearer " + donorToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.quantity").value(300.0));

        // Duplicate publish attempt -> 409
        mockMvc.perform(post("/api/events/" + eventId + "/publish-listing")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "preparedAt", now.minus(30, ChronoUnit.MINUTES).toString(),
                    "expiryAt", now.plus(6, ChronoUnit.HOURS).toString(),
                    "storageNotes", "Keep hot above 60C",
                    "allergenStatus", "NONE_DECLARED",
                    "attestationAccepted", true
                ))))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("DUPLICATE_EVENT_LISTING"));
    }
}

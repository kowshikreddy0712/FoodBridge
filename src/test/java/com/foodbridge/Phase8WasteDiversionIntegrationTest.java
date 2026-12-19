package com.foodbridge;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class Phase8WasteDiversionIntegrationTest extends AbstractMySqlIntegrationTest {

    @Test
    void wasteDiversionFiltersAcceptsCompatibleWasteAndExcludesFromHumanRedistribution() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        JsonNode donor = registerAndSelfVerify("Donor P8 " + suffix, "p8-donor-" + suffix + "@example.com",
            "DONOR", "Donor Org P8 " + suffix);
        String donorToken = donor.get("accessToken").asText();

        JsonNode rec = registerAndSelfVerify("Rec P8 " + suffix, "p8-rec-" + suffix + "@example.com",
            "RECIPIENT", "Rec Org P8 " + suffix);
        String recToken = rec.get("accessToken").asText();

        // Filter composting facilities
        String facResp = mockMvc.perform(get("/api/waste-facilities")
                .param("facilityType", "COMPOSTING")
                .param("wasteCategory", "COOKED_ORGANIC")
                .header("Authorization", "Bearer " + donorToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].facilityType").value("COMPOSTING"))
            .andExpect(jsonPath("$[0].simulated").value(true))
            .andReturn().getResponse().getContentAsString();
        long compostFacilityId = objectMapper.readTree(facResp).get(0).get("id").asLong();

        // Unsupported waste category at this composting hub -> 422 Unprocessable Entity
        mockMvc.perform(post("/api/waste-diversions")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "facilityId", compostFacilityId,
                    "wasteCategory", "PACKAGED_EXPIRED",
                    "quantity", 15.0,
                    "unit", "KG",
                    "diversionReason", "Expired packaged goods"
                ))))
            .andExpect(status().isUnprocessableEntity());

        // Recipient cannot record donor waste diversion -> 403 Forbidden
        mockMvc.perform(post("/api/waste-diversions")
                .header("Authorization", "Bearer " + recToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "facilityId", compostFacilityId,
                    "wasteCategory", "COOKED_ORGANIC",
                    "quantity", 10.0,
                    "unit", "KG",
                    "diversionReason", "Spoiled"
                ))))
            .andExpect(status().isForbidden());

        // Valid waste diversion -> 201 Created
        mockMvc.perform(post("/api/waste-diversions")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "facilityId", compostFacilityId,
                    "wasteCategory", "COOKED_ORGANIC",
                    "quantity", 25.5,
                    "unit", "KG",
                    "diversionReason", "Exceeded safe hot-holding time"
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.wasteCategory").value("COOKED_ORGANIC"))
            .andExpect(jsonPath("$.quantity").value(25.5));

        mockMvc.perform(get("/api/waste-diversions/me")
                .header("Authorization", "Bearer " + donorToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].facilityId").value(compostFacilityId));

        // Verify diverted waste is not counted as verified human redistribution
        mockMvc.perform(get("/api/reports/impact")
                .param("orgId", String.valueOf(donor.get("organization").get("id").asLong()))
                .header("Authorization", "Bearer " + donorToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.byUnit").isEmpty())
            .andExpect(jsonPath("$.summary.verifiedDonationsCount").value(0));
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

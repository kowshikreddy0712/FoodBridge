package com.foodbridge;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class Phase4CommunityKitchenIntegrationTest extends AbstractMySqlIntegrationTest {

    @Test
    void kitchenNightBridgeCapabilitiesInspectionAndOnwardTransfer() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        JsonNode kitchen = registerAndSelfVerify("Kitchen " + suffix, "p4-kit-" + suffix + "@example.com",
            "RECIPIENT", "NightBridge Kitchen " + suffix);
        String kitchenToken = kitchen.get("accessToken").asText();

        JsonNode partnerNgo = registerAndSelfVerify("Partner NGO " + suffix, "p4-ngo-" + suffix + "@example.com",
            "RECIPIENT", "Partner Shelter " + suffix);
        String ngoToken = partnerNgo.get("accessToken").asText();
        long partnerOrgId = partnerNgo.get("organization").get("id").asLong();

        // Non-kitchen NGO cannot access kitchen dashboard (403)
        mockMvc.perform(get("/api/kitchens/me/dashboard")
                .header("Authorization", "Bearer " + ngoToken))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("KITCHEN_CATEGORY_REQUIRED"));

        // Enable community kitchen + overnight windows
        mockMvc.perform(put("/api/kitchens/me/capabilities")
                .header("Authorization", "Bearer " + kitchenToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "registerAsCommunityKitchen", true,
                    "maxCapacity", 350,
                    "availableCapacity", 350,
                    "capacityUnit", "PORTION",
                    "refrigeratedStorage", true,
                    "hotHolding", true,
                    "ambientStorage", true,
                    "staffAvailable", true,
                    "acceptedCategories", "Prepared Meals"
                ))))
            .andExpect(status().isOk());

        List<Map<String, Object>> allHours = java.util.stream.IntStream.rangeClosed(1, 7)
            .mapToObj(dow -> Map.<String, Object>of(
                "dayOfWeek", dow,
                "openTime", "00:00",
                "closeTime", "23:59",
                "nightReceivingAvailable", true,
                "maxReceivingCapacity", 350,
                "availableCapacity", 350,
                "capacityUnit", "PORTION"
            )).toList();

        mockMvc.perform(put("/api/organizations/me/availability")
                .header("Authorization", "Bearer " + kitchenToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(allHours)))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/kitchens/available")
                .header("Authorization", "Bearer " + ngoToken)
                .param("category", "Prepared Meals")
                .param("requiredQty", "100"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].orgId").isNumber());

        // Link partner NGO
        mockMvc.perform(post("/api/kitchens/me/partnerships")
                .header("Authorization", "Bearer " + kitchenToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("partnerNgoOrgId", partnerOrgId))))
            .andExpect(status().isCreated());

        // Receive 300 PORTION batch
        Instant now = Instant.now();
        String batchJson = mockMvc.perform(post("/api/kitchens/me/receipts")
                .header("Authorization", "Bearer " + kitchenToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "title", "Marriage Biryani Batch " + suffix,
                    "foodCategory", "Prepared Meals",
                    "quantity", 300,
                    "unit", "PORTION",
                    "preparedAt", now.minus(1, ChronoUnit.HOURS).toString(),
                    "safeConsumptionDeadline", now.plus(6, ChronoUnit.HOURS).toString(),
                    "storageMethod", "HOT_HOLDING"
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.remainingQty").value(300.0))
            .andReturn().getResponse().getContentAsString();
        long batchId = objectMapper.readTree(batchJson).get("id").asLong();

        // Record inspection (280 accepted, 20 rejected requires rejectionReason)
        mockMvc.perform(post("/api/kitchens/me/inspections")
                .header("Authorization", "Bearer " + kitchenToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "batchId", batchId,
                    "outcome", "APPROVED_TEMP_STORAGE",
                    "acceptedQty", 280,
                    "rejectedQty", 20,
                    "temperatureC", 63.5,
                    "rejectionReason", "Top tray lid damaged"
                ))))
            .andExpect(status().isCreated());

        // Onward transfer of 150 PORTIONs to partner NGO
        mockMvc.perform(post("/api/kitchens/me/transfers")
                .header("Authorization", "Bearer " + kitchenToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "batchId", batchId,
                    "partnerNgoOrgId", partnerOrgId,
                    "quantity", 150
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.parentBatchId").value(batchId))
            .andExpect(jsonPath("$.status").value("DISTRIBUTED_ONWARD"));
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

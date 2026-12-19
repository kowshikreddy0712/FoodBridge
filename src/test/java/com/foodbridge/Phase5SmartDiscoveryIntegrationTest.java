package com.foodbridge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import com.foodbridge.discovery.RestaurantOrderStatEntity;
import com.foodbridge.discovery.RestaurantOrderStatRepository;
import com.foodbridge.organization.OrganizationEntity;
import com.foodbridge.organization.OrganizationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

class Phase5SmartDiscoveryIntegrationTest extends AbstractMySqlIntegrationTest {
    @Autowired
    private OrganizationRepository organizationRepository;

    @Autowired
    private RestaurantOrderStatRepository orderStatRepository;

    @Test
    void recipientOnlyAccessShortfallCalculationAndContactConsent() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        JsonNode donor1 = registerAndSelfVerify("Rest 1 " + suffix, "p5-d1-" + suffix + "@example.com",
            "DONOR", "LowDemand Bistro " + suffix);
        long donor1OrgId = donor1.get("organization").get("id").asLong();
        String donor1Token = donor1.get("accessToken").asText();

        JsonNode donor2 = registerAndSelfVerify("Rest 2 " + suffix, "p5-d2-" + suffix + "@example.com",
            "DONOR", "Private Bistro " + suffix);
        long donor2OrgId = donor2.get("organization").get("id").asLong();

        JsonNode recipient = registerAndSelfVerify("Rec P5 " + suffix, "p5-rec-" + suffix + "@example.com",
            "RECIPIENT", "Hope Kitchen P5 " + suffix);
        String recipientToken = recipient.get("accessToken").asText();

        String volResp = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "name", "Vol P5",
                    "email", "p5-vol-" + suffix + "@example.com",
                    "password", "Password123!",
                    "role", "VOLUNTEER"
                ))))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        String volToken = objectMapper.readTree(volResp).get("accessToken").asText();

        // Donor & Volunteer are forbidden from Smart Restaurant Discovery (403)
        mockMvc.perform(get("/api/discovery/restaurants")
                .header("Authorization", "Bearer " + donor1Token))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/discovery/restaurants")
                .header("Authorization", "Bearer " + volToken))
            .andExpect(status().isForbidden());

        // Authorize contact disclosure ONLY for donor1
        OrganizationEntity d1 = organizationRepository.findById(donor1OrgId).orElseThrow();
        d1.setContactDisclosureAuthorized(true);
        organizationRepository.save(d1);

        // 50% demand shortfall for donor1 (expected 100, actual 50, observations=5)
        RestaurantOrderStatEntity stat1 = new RestaurantOrderStatEntity();
        stat1.setDonorOrgId(donor1OrgId);
        stat1.setWeekday(5);
        stat1.setTimeSlot("19:00-22:00");
        stat1.setExpectedOrders(new BigDecimal("100.00"));
        stat1.setActualOrders(new BigDecimal("50.00"));
        stat1.setObservationCount(5);
        stat1.setClosingTime(LocalTime.of(22, 30));
        stat1.setSimulatedDemo(true);
        stat1.setRecordedAt(Instant.now());
        orderStatRepository.save(stat1);

        // Zero expected orders & insufficient observations for donor2 -> safely handled
        RestaurantOrderStatEntity stat2 = new RestaurantOrderStatEntity();
        stat2.setDonorOrgId(donor2OrgId);
        stat2.setWeekday(5);
        stat2.setTimeSlot("19:00-22:00");
        stat2.setExpectedOrders(BigDecimal.ZERO);
        stat2.setActualOrders(BigDecimal.ZERO);
        stat2.setObservationCount(1);
        stat2.setClosingTime(LocalTime.of(22, 0));
        stat2.setSimulatedDemo(true);
        stat2.setRecordedAt(Instant.now());
        orderStatRepository.save(stat2);

        String listJson = mockMvc.perform(get("/api/discovery/restaurants")
                .header("Authorization", "Bearer " + recipientToken)
                .param("q", suffix))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.disclaimer").value(
                "Lower restaurant demand indicates a potential opportunity. Food availability is not confirmed."))
            .andReturn().getResponse().getContentAsString();
        JsonNode restaurants = objectMapper.readTree(listJson).get("restaurants");
        assertThat(restaurants.size()).isEqualTo(2);

        // First result should be LowDemand Bistro with 50% shortfall and disclosed contact
        JsonNode first = restaurants.get(0);
        assertThat(first.get("demandShortfallPct").asDouble()).isEqualTo(50.0);
        assertThat(first.get("contactDisclosed").asBoolean()).isTrue();
        assertThat(first.get("contact").asText()).contains("@example.com");

        // Second result has 0% shortfall, INSUFFICIENT_DATA, and hidden contact
        JsonNode second = restaurants.get(1);
        assertThat(second.get("demandIndicator").asText()).isEqualTo("INSUFFICIENT_DATA");
        assertThat(second.get("contactDisclosed").asBoolean()).isFalse();
        assertThat(second.get("contact").isNull()).isTrue();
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

package com.foodbridge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class Phase9NgoFeedbackIntegrationTest extends AbstractMySqlIntegrationTest {

    @Test
    void feedbackLifecycleRespectsOrganizationOwnershipConsentAndValidation() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String orgName = "Hope Kitchen Feedback " + suffix;
        String otherOrgName = "Second Kitchen Feedback " + suffix;

        JsonNode recipient = registerAndSelfVerify("NGO User " + suffix, "fb-rec-" + suffix + "@example.com",
            "RECIPIENT", orgName);
        String recipientToken = recipient.get("accessToken").asText();

        JsonNode otherRecipient = registerAndSelfVerify("NGO Two " + suffix, "fb-rec2-" + suffix + "@example.com",
            "RECIPIENT", otherOrgName);
        String otherToken = otherRecipient.get("accessToken").asText();

        JsonNode donor = registerAndSelfVerify("Donor FB " + suffix, "fb-donor-" + suffix + "@example.com",
            "DONOR", "Donor Org FB " + suffix);
        String donorToken = donor.get("accessToken").asText();

        JsonNode pending = registerWithoutVerify("Pending NGO " + suffix, "fb-pending-" + suffix + "@example.com",
            "RECIPIENT", "Pending Kitchen " + suffix);
        String pendingToken = pending.get("accessToken").asText();

        // Public testimonials are readable without authentication.
        mockMvc.perform(get("/api/feedback/public"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray());

        // Unauthenticated submit is rejected.
        mockMvc.perform(post("/api/feedback")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "rating", 5,
                    "feedback", "No auth attempt",
                    "publicConsent", true
                ))))
            .andExpect(status().isUnauthorized());

        // Unapproved NGO and donors cannot submit.
        mockMvc.perform(post("/api/feedback")
                .header("Authorization", "Bearer " + pendingToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "rating", 4,
                    "feedback", "Pending org attempt",
                    "publicConsent", true
                ))))
            .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/feedback")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "rating", 4,
                    "feedback", "Donor attempt",
                    "publicConsent", true
                ))))
            .andExpect(status().isForbidden());

        // Validation failures.
        mockMvc.perform(post("/api/feedback")
                .header("Authorization", "Bearer " + recipientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "rating", 6,
                    "feedback", "Rating out of range"
                ))))
            .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/feedback")
                .header("Authorization", "Bearer " + recipientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "rating", 0,
                    "feedback", "Rating out of range"
                ))))
            .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/feedback")
                .header("Authorization", "Bearer " + recipientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "rating", 5,
                    "feedback", "   "
                ))))
            .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/feedback")
                .header("Authorization", "Bearer " + recipientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "rating", 5,
                    "feedback", "x".repeat(301)
                ))))
            .andExpect(status().isBadRequest());

        // No feedback yet.
        mockMvc.perform(get("/api/feedback/me")
                .header("Authorization", "Bearer " + recipientToken))
            .andExpect(status().isNotFound());

        // Submit with no consent field -> defaults to false and stays private.
        String created = mockMvc.perform(post("/api/feedback")
                .header("Authorization", "Bearer " + recipientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "rating", 4,
                    "feedback", "  Great coordination for our kitchen.  "
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.ngoName").value(orgName))
            .andExpect(jsonPath("$.rating").value(4))
            .andExpect(jsonPath("$.feedback").value("Great coordination for our kitchen."))
            .andExpect(jsonPath("$.publicConsent").value(false))
            .andReturn().getResponse().getContentAsString();
        long feedbackId = objectMapper.readTree(created).get("id").asLong();

        // Duplicate submission blocked.
        mockMvc.perform(post("/api/feedback")
                .header("Authorization", "Bearer " + recipientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "rating", 5,
                    "feedback", "Duplicate attempt"
                ))))
            .andExpect(status().isConflict());

        // Private feedback is not public.
        assertThat(publicContent()).noneMatch(node -> node.get("id").asLong() == feedbackId);

        // Another NGO cannot read, modify, or delete this feedback.
        mockMvc.perform(get("/api/feedback/me")
                .header("Authorization", "Bearer " + otherToken))
            .andExpect(status().isNotFound());
        mockMvc.perform(put("/api/feedback/me")
                .header("Authorization", "Bearer " + otherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "rating", 1,
                    "feedback", "Cross-organization tampering",
                    "publicConsent", true
                ))))
            .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/feedback/me")
                .header("Authorization", "Bearer " + otherToken))
            .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/feedback/me")
                .header("Authorization", "Bearer " + recipientToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(feedbackId))
            .andExpect(jsonPath("$.feedback").value("Great coordination for our kitchen."));

        // Enable public consent and verify it appears as a testimonial.
        mockMvc.perform(put("/api/feedback/me")
                .header("Authorization", "Bearer " + recipientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "rating", 5,
                    "feedback", "Wonderful rescue network — our meals arrive on time.",
                    "publicConsent", true
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rating").value(5))
            .andExpect(jsonPath("$.publicConsent").value(true));

        JsonNode publicEntry = findPublic(feedbackId);
        assertThat(publicEntry).isNotNull();
        assertThat(publicEntry.get("ngoName").asText()).isEqualTo(orgName);
        assertThat(publicEntry.get("rating").asInt()).isEqualTo(5);
        assertThat(publicEntry.get("feedback").asText())
            .isEqualTo("Wonderful rescue network — our meals arrive on time.");
        assertThat(publicEntry.has("organizationId")).isFalse();
        assertThat(publicEntry.has("submittedBy")).isFalse();

        // Negative feedback with consent is still displayed (not hidden by rating).
        mockMvc.perform(put("/api/feedback/me")
                .header("Authorization", "Bearer " + recipientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "rating", 1,
                    "feedback", "Pickup windows were difficult this week, please improve.",
                    "publicConsent", true
                ))))
            .andExpect(status().isOk());
        JsonNode negativeEntry = findPublic(feedbackId);
        assertThat(negativeEntry).isNotNull();
        assertThat(negativeEntry.get("rating").asInt()).isEqualTo(1);

        // Withdrawing consent removes it from public display.
        mockMvc.perform(put("/api/feedback/me")
                .header("Authorization", "Bearer " + recipientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "rating", 5,
                    "feedback", "Updated again but private now.",
                    "publicConsent", false
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.publicConsent").value(false));
        assertThat(findPublic(feedbackId)).isNull();

        // Delete own feedback; subsequent read is 404 and record is gone.
        mockMvc.perform(delete("/api/feedback/me")
                .header("Authorization", "Bearer " + recipientToken))
            .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/feedback/me")
                .header("Authorization", "Bearer " + recipientToken))
            .andExpect(status().isNotFound());

        // The NGO can submit again after deletion.
        mockMvc.perform(post("/api/feedback")
                .header("Authorization", "Bearer " + recipientToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "rating", 3,
                    "feedback", "Fresh start after deletion",
                    "publicConsent", false
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.ngoName").value(orgName));
    }

    private JsonNode publicContent() throws Exception {
        String body = mockMvc.perform(get("/api/feedback/public").param("size", "50"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("content");
    }

    private JsonNode findPublic(long id) throws Exception {
        for (JsonNode node : publicContent()) {
            if (node.get("id").asLong() == id) {
                return node;
            }
        }
        return null;
    }

    private JsonNode registerWithoutVerify(String name, String email, String role, String orgName) throws Exception {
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

    private JsonNode registerAndSelfVerify(String name, String email, String role, String orgName) throws Exception {
        JsonNode node = registerWithoutVerify(name, email, role, orgName);
        String token = node.get("accessToken").asText();

        Map<String, Object> verifyBody = new HashMap<>();
        verifyBody.put("serviceArea", "Downtown");
        verifyBody.put("contact", email);
        verifyBody.put("complianceAttested", true);
        mockMvc.perform(post("/api/organizations/me/verify")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(verifyBody)))
            .andExpect(status().isOk());
        return node;
    }
}

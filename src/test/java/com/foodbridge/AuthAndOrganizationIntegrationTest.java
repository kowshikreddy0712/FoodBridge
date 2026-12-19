package com.foodbridge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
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
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthAndOrganizationIntegrationTest extends AbstractMySqlIntegrationTest {
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void registrationLoginRefreshAndOrganizationVerificationFlow() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String donorEmail = "donor-" + suffix + "@example.com";
        String recipientEmail = "recipient-" + suffix + "@example.com";
        String adminEmail = "admin-" + suffix + "@example.com";

        // 1. Self-registering as ADMIN is forbidden
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "name", "Fake Admin",
                    "email", "fake-" + suffix + "@example.com",
                    "password", "Password123!",
                    "role", "ADMIN"
                ))))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("ADMIN_REGISTRATION_FORBIDDEN"));

        // 2. Register Donor -> creates PENDING organization
        String donorResponse = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "name", "Donor Owner",
                    "email", donorEmail,
                    "password", "Password123!",
                    "role", "DONOR",
                    "organizationName", "Bistro " + suffix,
                    "serviceArea", "Downtown",
                    "contact", donorEmail
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.refreshToken").isNotEmpty())
            .andExpect(jsonPath("$.organization.verificationStatus").value("PENDING"))
            .andReturn().getResponse().getContentAsString();

        JsonNode donorJson = objectMapper.readTree(donorResponse);
        String donorToken = donorJson.get("accessToken").asText();
        String donorRefresh = donorJson.get("refreshToken").asText();
        long donorOrgId = donorJson.get("organization").get("id").asLong();

        // 3. Duplicate email returns 409
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "name", "Dup",
                    "email", donorEmail,
                    "password", "Password123!",
                    "role", "DONOR",
                    "organizationName", "Dup Org"
                ))))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_EXISTS"));

        // 4. Unauthenticated /me returns 401
        mockMvc.perform(get("/api/auth/me"))
            .andExpect(status().isUnauthorized());

        // 5. Authenticated /me returns user & org
        mockMvc.perform(get("/api/auth/me")
                .header("Authorization", "Bearer " + donorToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.email").value(donorEmail))
            .andExpect(jsonPath("$.organization.id").value(donorOrgId));

        // 6. Refresh token rotates old token
        String refreshedJson = mockMvc.perform(post("/api/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("refreshToken", donorRefresh))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.refreshToken").isNotEmpty())
            .andReturn().getResponse().getContentAsString();
        String newRefresh = objectMapper.readTree(refreshedJson).get("refreshToken").asText();
        assertThat(newRefresh).isNotEqualTo(donorRefresh);

        // Old refresh token is now rejected
        mockMvc.perform(post("/api/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("refreshToken", donorRefresh))))
            .andExpect(status().isUnauthorized());

        // 7. Register Recipient
        String recResponse = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "name", "Recipient Owner",
                    "email", recipientEmail,
                    "password", "Password123!",
                    "role", "RECIPIENT",
                    "organizationName", "Kitchen " + suffix,
                    "serviceArea", "Downtown"
                ))))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        String recipientToken = objectMapper.readTree(recResponse).get("accessToken").asText();

        // 8. Cross-tenant org read returns 404 (ADR-0003)
        mockMvc.perform(get("/api/organizations/" + donorOrgId)
                .header("Authorization", "Bearer " + recipientToken))
            .andExpect(status().isNotFound());

        // 9. Non-admin cannot approve organization (403)
        mockMvc.perform(patch("/api/organizations/" + donorOrgId + "/verification")
                .header("Authorization", "Bearer " + donorToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("verificationStatus", "APPROVED"))))
            .andExpect(status().isForbidden());

        // 10. Admin approves organization
        UserEntity admin = new UserEntity();
        admin.setName("Admin User");
        admin.setEmail(adminEmail);
        admin.setPasswordHash(passwordEncoder.encode("Admin123!"));
        admin.setRole(UserRole.ADMIN);
        admin.setStatus(UserStatus.ACTIVE);
        admin.setCreatedAt(Instant.now());
        admin.setUpdatedAt(Instant.now());
        userRepository.save(admin);

        String adminLogin = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", adminEmail,
                    "password", "Admin123!"
                ))))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        String adminToken = objectMapper.readTree(adminLogin).get("accessToken").asText();

        mockMvc.perform(patch("/api/organizations/" + donorOrgId + "/verification")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "verificationStatus", "APPROVED",
                    "notes", "Verified business license"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.verificationStatus").value("APPROVED"));
    }

    @Test
    void bruteForceLoginLockoutAfterFiveFailedAttempts() throws Exception {
        String email = "lockout-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "name", "Lockout Volunteer",
                    "email", email,
                    "password", "CorrectPass123!",
                    "role", "VOLUNTEER"
                ))))
            .andExpect(status().isCreated());

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(Map.of(
                        "email", email,
                        "password", "WrongPassword!"
                    ))))
                .andExpect(status().isUnauthorized());
        }

        // 6th attempt even with correct password returns 423 LOCKED
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", email,
                    "password", "CorrectPass123!"
                ))))
            .andExpect(status().isLocked())
            .andExpect(jsonPath("$.code").value("ACCOUNT_LOCKED"));
    }

    @Test
    void selfServiceOrganizationVerificationAndPublicOverview() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String resp = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "name", "Self Verify Bistro",
                    "email", "self-" + suffix + "@example.com",
                    "password", "Password123!",
                    "role", "DONOR",
                    "organizationName", "Self Org " + suffix,
                    "serviceArea", "Downtown",
                    "contact", "self-" + suffix + "@example.com"
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.organization.verificationStatus").value("PENDING"))
            .andReturn().getResponse().getContentAsString();
        String token = objectMapper.readTree(resp).get("accessToken").asText();

        mockMvc.perform(post("/api/organizations/me/verify")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "serviceArea", "Downtown",
                    "contact", "+1-555-0100",
                    "complianceAttested", true
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.verificationStatus").value("APPROVED"));

        mockMvc.perform(get("/api/public/overview"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.availablePreview").isArray());
    }
}

package com.foodbridge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.foodbridge.auth.UserRepository;
import com.foodbridge.listing.FoodListingRepository;
import com.foodbridge.listing.FoodUnit;
import com.foodbridge.listing.ListingStatus;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@AutoConfigureMockMvc
class FoodBridgeApplicationTest {
    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0")
        .withDatabaseName("foodbridge")
        .withUsername("foodbridge")
        .withPassword("foodbridge");

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry registry) {
        registry.add("JWT_SECRET", () -> "test-secret-that-is-at-least-32-bytes-long");
        if (MYSQL.isRunning()) {
            registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
            registry.add("spring.datasource.username", MYSQL::getUsername);
            registry.add("spring.datasource.password", MYSQL::getPassword);
        }
    }

    @Autowired
    private Environment environment;

    @Autowired
    private FoodListingRepository foodListingRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void contextLoadsAndFlywayConfigIsEnabled() {
        assertThat(environment.getProperty("spring.flyway.enabled", Boolean.class)).isTrue();
    }

    @Test
    void demoAccountsAreNotSeededOutsideTheDevelopmentProfile() {
        assertThat(environment.acceptsProfiles(org.springframework.core.env.Profiles.of("dev"))).isFalse();
        assertThat(userRepository.existsByEmailIgnoreCase("donor@foodbridge.org")).isFalse();
    }

    @Test
    void districtSupplyAggregationQueryRunsAgainstMigratedSchema() {
        assertThat(foodListingRepository.summarizeAvailableByDistrict(
            ListingStatus.AVAILABLE,
            Instant.now(),
            FoodUnit.PORTION
        )).isEmpty();
    }

    @Test
    void swaggerListsAuthenticationEndpoints() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.paths['/api/auth/register'].post").exists())
            .andExpect(jsonPath("$.paths['/api/auth/login'].post").exists())
            .andExpect(jsonPath("$.paths['/api/auth/me'].get").exists())
            .andExpect(jsonPath("$.paths['/api/auth/register'].post.security").isEmpty())
            .andExpect(jsonPath("$.paths['/api/auth/login'].post.security").isEmpty());
    }

    @Test
    void unauthenticatedRequestUsesTheStandardErrorContract() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.timestamp").exists())
            .andExpect(jsonPath("$.status").value(401))
            .andExpect(jsonPath("$.error").value("Unauthorized"))
            .andExpect(jsonPath("$.message").isNotEmpty())
            .andExpect(jsonPath("$.path").value("/api/auth/me"))
            .andExpect(jsonPath("$.fieldErrors").isArray())
            .andExpect(jsonPath("$.detail").doesNotExist());
    }

    @Test
    void invalidRegistrationReturnsFieldErrors() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.fieldErrors[0].field").isNotEmpty())
            .andExpect(jsonPath("$.fieldErrors[0].message").isNotEmpty());
    }

    @Test
    void unknownApiPathUsesTheStandardNotFoundErrorContract() throws Exception {
        mockMvc.perform(get("/api/unknown")
                .with(SecurityMockMvcRequestPostProcessors.user("test-user")))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.message").isNotEmpty())
            .andExpect(jsonPath("$.path").value("/api/unknown"))
            .andExpect(jsonPath("$.fieldErrors").isArray());
    }
}

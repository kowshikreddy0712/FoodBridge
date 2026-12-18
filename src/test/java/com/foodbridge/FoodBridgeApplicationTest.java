package com.foodbridge;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;

import com.foodbridge.listing.FoodListingRepository;
import com.foodbridge.listing.FoodUnit;
import com.foodbridge.listing.ListingStatus;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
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

    @Test
    void contextLoadsAndFlywayConfigIsEnabled() {
        assertThat(environment.getProperty("spring.flyway.enabled", Boolean.class)).isTrue();
    }

    @Test
    void districtSupplyAggregationQueryRunsAgainstMigratedSchema() {
        assertThat(foodListingRepository.summarizeAvailableByDistrict(
            ListingStatus.AVAILABLE,
            Instant.now(),
            FoodUnit.PORTION
        )).isEmpty();
    }
}

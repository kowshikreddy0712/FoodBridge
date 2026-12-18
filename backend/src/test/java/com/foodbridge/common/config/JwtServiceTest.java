package com.foodbridge.common.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.time.ZoneOffset;
import java.util.Date;

import org.junit.jupiter.api.Test;

import com.foodbridge.auth.User;
import com.foodbridge.auth.UserRole;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

class JwtServiceTest {
    private static final String SECRET = "a-test-secret-that-is-at-least-32-bytes-long";

    @Test
    void tokenExpiresAfterConfiguredMinutes() {
        Instant now = Instant.parse("2025-01-01T00:00:00Z");
        Clock clock = Clock.fixed(now, ZoneOffset.UTC);
        JwtService jwtService = new JwtService(SECRET, 60, clock);
        User user = new User("Test Volunteer", "volunteer@example.org", "hash", UserRole.VOLUNTEER, null, now);

        String token = jwtService.generateToken(user);
        Instant expiry = Jwts.parser()
            .verifyWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
            .clock(() -> Date.from(now))
            .build()
            .parseSignedClaims(token)
            .getPayload()
            .getExpiration()
            .toInstant();

        assertThat(expiry).isEqualTo(now.plus(60, ChronoUnit.MINUTES));
    }
}

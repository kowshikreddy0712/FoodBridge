package com.foodbridge.common.config;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.mock.env.MockEnvironment;

import java.util.Map;

class JwtStartupValidatorTest {
    @Test
    void rejectsMissingJwtSecret() {
        MockEnvironment environment = new MockEnvironment();
        environment.setProperty("JWT_SECRET", "");

        assertThatThrownBy(() -> new JwtStartupValidator(environment).afterPropertiesSet())
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("JWT_SECRET");
    }

    @Test
    void accepts32ByteJwtSecret() {
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().addFirst(new MapPropertySource(
            "test",
            Map.of("JWT_SECRET", "12345678901234567890123456789012")));

        assertThatCode(() -> new JwtStartupValidator(environment).afterPropertiesSet())
            .doesNotThrowAnyException();
    }
}

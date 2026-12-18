package com.foodbridge.common.config;

import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
public class JwtStartupValidator implements InitializingBean {
    private final Environment environment;

    public JwtStartupValidator(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void afterPropertiesSet() {
        String secret = environment.getProperty("app.jwt.secret");
        if (secret == null || secret.isBlank()) {
            secret = environment.getProperty("JWT_SECRET");
        }
        if (secret == null || secret.trim().isEmpty()) {
            throw new IllegalStateException("JWT_SECRET is required");
        }
        if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET must be at least 256 bits (32 bytes)");
        }
    }
}

package com.foodbridge.reservation;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import com.foodbridge.common.config.FoodBridgeProperties;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

@Service
public class ConfirmationCodeService {
    private static final char[] ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();

    private final byte[] hmacSecret;

    public ConfirmationCodeService(Environment environment, FoodBridgeProperties properties) {
        String secret = properties.getSecurity().getConfirmationCodeSecret();
        if (secret == null || secret.isBlank()) {
            secret = environment.getProperty("JWT_SECRET", "");
        }
        if (secret.isBlank()) {
            secret = properties.getJwt().getSecret();
        }
        this.hmacSecret = secret.getBytes(StandardCharsets.UTF_8);
    }

    public String generateCode() {
        StringBuilder sb = new StringBuilder(6);
        for (int i = 0; i < 6; i++) {
            sb.append(ALPHABET[RANDOM.nextInt(ALPHABET.length)]);
        }
        return sb.toString();
    }

    public String hmacHex(String code) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(hmacSecret, "HmacSHA256"));
            byte[] bytes = mac.doFinal(code.trim().toUpperCase().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to compute HMAC", ex);
        }
    }

    public boolean matches(String rawCode, String expectedHash) {
        if (rawCode == null || expectedHash == null) {
            return false;
        }
        String candidate = hmacHex(rawCode);
        return MessageDigest.isEqual(
            candidate.getBytes(StandardCharsets.UTF_8),
            expectedHash.getBytes(StandardCharsets.UTF_8));
    }
}

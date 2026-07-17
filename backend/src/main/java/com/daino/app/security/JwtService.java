package com.daino.app.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.daino.app.controller.exception.ApiException;
import com.daino.app.model.Role;
import com.daino.app.model.User;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class JwtService {

    private static final Base64.Encoder BASE64_URL = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder BASE64_URL_DECODER = Base64.getUrlDecoder();

    private final ObjectMapper objectMapper;
    private final byte[] secret;
    private final Duration expiration;
    private final Clock clock = Clock.systemUTC();

    public JwtService(ObjectMapper objectMapper,
            @Value("${APP_JWT_SECRET:}") String secret,
            @Value("${APP_JWT_EXPIRATION_MINUTES:480}") long expirationMinutes) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("APP_JWT_SECRET must contain at least 32 characters in production.");
        }
        if (expirationMinutes < 5 || expirationMinutes > 1440) {
            throw new IllegalStateException("APP_JWT_EXPIRATION_MINUTES must be between 5 and 1440.");
        }
        this.objectMapper = objectMapper;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.expiration = Duration.ofMinutes(expirationMinutes);
    }

    public String issue(User user) {
        Instant now = clock.instant();
        return signed(Map.of(
                "sub", user.getId(),
                "role", user.getRole().name(),
                "iat", now.getEpochSecond(),
                "exp", now.plus(expiration).getEpochSecond()));
    }

    public AuthenticatedUser verify(String token) {
        String[] parts = token == null ? new String[0] : token.split("\\.", -1);
        if (parts.length != 3 || !MessageDigest.isEqual(signature(parts[0] + "." + parts[1]).getBytes(StandardCharsets.US_ASCII),
                parts[2].getBytes(StandardCharsets.US_ASCII))) {
            throw ApiException.forbidden("El token de sesión no es válido.");
        }
        try {
            Map<String, Object> payload = objectMapper.readValue(BASE64_URL_DECODER.decode(parts[1]), new TypeReference<>() {});
            long expiresAt = ((Number) payload.get("exp")).longValue();
            if (clock.instant().getEpochSecond() >= expiresAt) {
                throw ApiException.forbidden("La sesión expiró.");
            }
            return new AuthenticatedUser(((Number) payload.get("sub")).longValue(), Role.parse((String) payload.get("role")));
        } catch (ApiException exception) {
            throw exception;
        } catch (Exception exception) {
            throw ApiException.forbidden("El token de sesión no es válido.");
        }
    }

    private String signed(Map<String, Object> payload) {
        try {
            String header = BASE64_URL.encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
            String body = BASE64_URL.encodeToString(objectMapper.writeValueAsBytes(payload));
            return header + "." + body + "." + signature(header + "." + body);
        } catch (Exception exception) {
            throw new IllegalStateException("Could not create the session.", exception);
        }
    }

    private String signature(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return BASE64_URL.encodeToString(mac.doFinal(value.getBytes(StandardCharsets.US_ASCII)));
        } catch (Exception exception) {
            throw new IllegalStateException("Could not validate the session.", exception);
        }
    }
}

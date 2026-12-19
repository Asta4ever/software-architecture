package com.travelbook.auth_service.security;

import com.travelbook.auth_service.entity.User;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
    private final byte[] secret;
    private final long expirationMinutes;

    public JwtService(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiration-minutes:60}") long expirationMinutes) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.expirationMinutes = expirationMinutes;
    }

    public String generateToken(User user) {
        long now = Instant.now().getEpochSecond();
        long exp = now + expirationMinutes * 60;
        String header = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
        String payload = "{\"sub\":\"" + user.getId() + "\",\"email\":\"" +
                escape(user.getEmail()) + "\",\"role\":\"" + user.getRole().name() +
                "\",\"iat\":" + now + ",\"exp\":" + exp + "}";
        String unsigned = base64Url(header) + "." + base64Url(payload);
        return unsigned + "." + sign(unsigned);
    }

    public String validateAndGetEmail(String token) {
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new IllegalArgumentException("Invalid JWT");
        }
        String unsigned = parts[0] + "." + parts[1];
        if (!constantTimeEquals(sign(unsigned), parts[2])) {
            throw new IllegalArgumentException("Invalid JWT");
        }
        String payloadJson = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        long exp = extractLong(payloadJson, "\"exp\":");
        if (exp <= Instant.now().getEpochSecond()) {
            throw new IllegalArgumentException("Expired JWT");
        }
        return extractString(payloadJson, "\"email\":\"", "\"");
    }

    public UUID validateAndGetUserId(String token) {
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new IllegalArgumentException("Invalid JWT");
        }
        String unsigned = parts[0] + "." + parts[1];
        if (!constantTimeEquals(sign(unsigned), parts[2])) {
            throw new IllegalArgumentException("Invalid JWT");
        }
        String payloadJson = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        long exp = extractLong(payloadJson, "\"exp\":");
        if (exp <= Instant.now().getEpochSecond()) {
            throw new IllegalArgumentException("Expired JWT");
        }
        return UUID.fromString(extractString(payloadJson, "\"sub\":\"", "\""));
    }

    public String validateAndGetRole(String token) {
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new IllegalArgumentException("Invalid JWT");
        }
        String unsigned = parts[0] + "." + parts[1];
        if (!constantTimeEquals(sign(unsigned), parts[2])) {
            throw new IllegalArgumentException("Invalid JWT");
        }
        String payloadJson = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        long exp = extractLong(payloadJson, "\"exp\":");
        if (exp <= Instant.now().getEpochSecond()) {
            throw new IllegalArgumentException("Expired JWT");
        }
        return extractString(payloadJson, "\"role\":\"", "\"");
    }

    private String sign(String unsigned) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return base64UrlBytes(mac.doFinal(unsigned.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to sign JWT", ex);
        }
    }

    private String base64Url(String value) {
        return base64UrlBytes(value.getBytes(StandardCharsets.UTF_8));
    }

    private String base64UrlBytes(byte[] value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    private boolean constantTimeEquals(String left, String right) {
        if (left.length() != right.length()) {
            return false;
        }
        int result = 0;
        for (int i = 0; i < left.length(); i++) {
            result |= left.charAt(i) ^ right.charAt(i);
        }
        return result == 0;
    }

    private long extractLong(String json, String marker) {
        int start = json.indexOf(marker) + marker.length();
        int end = start;
        while (end < json.length() && Character.isDigit(json.charAt(end))) {
            end++;
        }
        return Long.parseLong(json.substring(start, end));
    }

    private String extractString(String json, String prefix, String suffix) {
        int start = json.indexOf(prefix) + prefix.length();
        int end = json.indexOf(suffix, start);
        return json.substring(start, end);
    }

    private String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}

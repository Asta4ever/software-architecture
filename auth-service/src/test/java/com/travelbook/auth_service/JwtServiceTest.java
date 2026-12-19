package com.travelbook.auth_service;

import static org.junit.jupiter.api.Assertions.*;

import com.travelbook.auth_service.entity.User;
import com.travelbook.auth_service.enums.Role;
import com.travelbook.auth_service.security.JwtService;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private final JwtService jwtService =
            new JwtService("unit-test-secret-key-at-least-32-characters", 5);

    @Test
    void generatedTokenPreservesUserClaims() {
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);
        user.setEmail("traveller@example.com");
        user.setRole(Role.USER);

        String token = jwtService.generateToken(user);

        assertEquals(userId, jwtService.validateAndGetUserId(token));
        assertEquals("traveller@example.com", jwtService.validateAndGetEmail(token));
        assertEquals("USER", jwtService.validateAndGetRole(token));
    }

    @Test
    void rejectsTamperedSignature() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("traveller@example.com");
        user.setRole(Role.USER);
        String token = jwtService.generateToken(user);
        String tampered = token.substring(0, token.length() - 1)
                + (token.endsWith("a") ? "b" : "a");

        assertThrows(IllegalArgumentException.class,
                () -> jwtService.validateAndGetUserId(tampered));
    }

    @Test
    void rejectsExpiredToken() {
        JwtService expiredJwtService =
                new JwtService("unit-test-secret-key-at-least-32-characters", 0);
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("traveller@example.com");
        user.setRole(Role.USER);
        String token = expiredJwtService.generateToken(user);

        assertThrows(IllegalArgumentException.class,
                () -> expiredJwtService.validateAndGetEmail(token));
    }
}

package com.travelbook.auth_service;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class PasswordEncodingTest {

    @Test
    void bcryptHashDoesNotExposePasswordAndMatchesOriginal() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String password = "travelbook-password-123";
        String encoded = encoder.encode(password);

        assertNotEquals(password, encoded);
        assertTrue(encoder.matches(password, encoded));
        assertFalse(encoder.matches("different-password", encoded));
    }
}

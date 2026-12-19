package com.travelbook.auth_service;

import static org.junit.jupiter.api.Assertions.*;

import com.travelbook.auth_service.entity.RefreshToken;
import com.travelbook.auth_service.entity.User;
import com.travelbook.auth_service.enums.Role;
import com.travelbook.auth_service.repository.RefreshTokenRepository;
import com.travelbook.auth_service.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
class DatabaseEntityMappingTest {
    @Autowired private UserRepository users;
    @Autowired private RefreshTokenRepository refreshTokens;

    @Test
    @Transactional
    void persistsAndReadsUserAndRefreshTokenUsingChar36Ids() {
        User user = new User();
        user.setEmail(UUID.randomUUID() + "@travelbook.test");
        user.setPassword("test-hash");
        user.setFirstName("Test");
        user.setLastName("User");
        user.setRole(Role.USER);
        user.setActive(true);
        user = users.saveAndFlush(user);
        assertNotNull(user.getId());
        assertEquals(user.getId(), users.findById(user.getId()).orElseThrow().getId());

        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(UUID.randomUUID().toString());
        token.setExpiresAt(LocalDateTime.now().plusDays(1));
        token.setRevoked(false);
        token = refreshTokens.saveAndFlush(token);
        assertEquals(user.getId(), refreshTokens.findById(token.getId()).orElseThrow().getUser().getId());

        token.setRevoked(true);
        refreshTokens.saveAndFlush(token);
        assertTrue(refreshTokens.findById(token.getId()).orElseThrow().getRevoked());

        refreshTokens.delete(token);
        users.delete(user);
        users.flush();
    }
}

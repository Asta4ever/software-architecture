package com.travelbook.auth_service.dto;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String email,
        String firstName,
        String lastName,
        String phone,
        String role,
        boolean active,
        Instant createdAt
) {}

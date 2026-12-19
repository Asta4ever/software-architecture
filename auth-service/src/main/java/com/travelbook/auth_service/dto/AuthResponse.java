package com.travelbook.auth_service.dto;

import java.util.UUID;

public record AuthResponse(String token, UUID userId, String email, String role) {}

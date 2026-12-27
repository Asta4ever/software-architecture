package com.travelbook.hotel_service.messaging;

import java.util.Map;
import java.util.UUID;

public record EventEnvelope(UUID eventId, UUID bookingId, String eventType, Map<String, Object> payload) {}

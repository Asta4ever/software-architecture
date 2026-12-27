package com.travelbook.payment_service.messaging;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record EventEnvelope(UUID eventId, UUID bookingId, String type, Integer version, String occurredAt,
                            Map<String, Object> payload) {

    public EventEnvelope(UUID eventId, UUID bookingId, String type, Map<String, Object> payload) {
        this(eventId, bookingId, type, 1, Instant.now().toString(), payload);
    }
}

package com.travelbook.booking_service.messaging;

import java.time.Instant;
import java.util.UUID;

public record EventEnvelope(UUID eventId, UUID bookingId, String type, Integer version, String occurredAt,
                            Object payload) {

    public EventEnvelope(UUID eventId, UUID bookingId, String type, Object payload) {
        this(eventId, bookingId, type, 1, Instant.now().toString(), payload);
    }
}

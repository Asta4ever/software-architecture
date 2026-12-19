package com.travelbook.booking_service.messaging;
import java.util.UUID;
public record EventEnvelope(UUID eventId,UUID bookingId,String eventType,Object payload){}

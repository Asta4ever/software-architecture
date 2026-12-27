package com.travelbook.booking_service.messaging;

import com.travelbook.booking_service.entity.*;
import com.travelbook.booking_service.enums.*;
import com.travelbook.booking_service.repository.*;
import com.travelbook.booking_service.service.BookingService;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class BookingEventListener {
    private final BookingRepository bookings;
    private final BookingEventRepository events;
    private final BookingService bookingService;

    public BookingEventListener(BookingRepository bookings, BookingEventRepository events,
                                BookingService bookingService) {
        this.bookings = bookings;
        this.events = events;
        this.bookingService = bookingService;
    }

    @RabbitListener(queues = "booking.events.queue")
    @Transactional
    public void onEvent(EventEnvelope envelope) {
        if (envelope == null || envelope.eventId() == null ||
            events.countByEventId(envelope.eventId().toString()) > 0) {
            return;
        }
        Booking booking = bookings.findById(envelope.bookingId()).orElse(null);
        if (booking == null) return;

        BookingEvent event = new BookingEvent();
        event.setBooking(booking);
        event.setEventType(envelope.eventType());
        event.setEventId(envelope.eventId());
        event.setEventData(Map.of("eventId", envelope.eventId().toString(), "payload", envelope.payload()));
        events.save(event);

        switch (envelope.eventType()) {
            case "FlightReserved" -> reserved(booking, BookingItemType.FLIGHT, envelope);
            case "HotelReserved" -> reserved(booking, BookingItemType.HOTEL, envelope);
            case "CarReserved" -> reserved(booking, BookingItemType.CAR, envelope);
            case "FlightReservationFailed", "HotelReservationFailed", "CarReservationFailed",
                 "PaymentFailed" ->
                bookingService.failService(booking.getId(), reason(envelope), envelope.eventId());
            case "PaymentCompleted" ->
                bookingService.confirmPayment(booking.getId());
            default -> { }
        }
    }

    private void reserved(Booking booking, BookingItemType type, EventEnvelope envelope) {
        Map<?, ?> payload = (Map<?, ?>) envelope.payload();
        bookingService.confirmReservation(booking.getId(), type,
                UUID.fromString((String) payload.get("reservationId")),
                new BigDecimal((String) payload.get("price")),
                (String) payload.get("currency"));
    }

    private String reason(EventEnvelope envelope) {
        Object reason = envelope.payload() instanceof Map<?, ?> payload ? payload.get("reason") : null;
        return reason == null ? envelope.eventType() : envelope.eventType() + ": " + reason;
    }
}

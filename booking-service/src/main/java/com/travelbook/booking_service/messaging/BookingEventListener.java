package com.travelbook.booking_service.messaging;

import com.travelbook.booking_service.entity.*;
import com.travelbook.booking_service.enums.*;
import com.travelbook.booking_service.repository.*;
import com.travelbook.booking_service.service.BookingService;
import java.util.Map;
import java.util.UUID;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class BookingEventListener {
    private final BookingRepository bookings;
    private final BookingEventRepository events;
    private final BookingService bookingService;
    private final RabbitTemplate rabbitTemplate;

    public BookingEventListener(BookingRepository bookings, BookingEventRepository events,
                                BookingService bookingService, RabbitTemplate rabbitTemplate) {
        this.bookings = bookings;
        this.events = events;
        this.bookingService = bookingService;
        this.rabbitTemplate = rabbitTemplate;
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
            case "FlightReserved", "HotelReserved", "CarReserved" ->
                markReservationConfirmed(booking, envelope.eventType());
            case "FlightReservationFailed", "HotelReservationFailed", "CarReservationFailed",
                 "PaymentFailed" ->
                bookingService.failService(booking.getId(), envelope.eventType(), envelope.eventId());
            case "PaymentCompleted" ->
                bookingService.confirmPayment(booking.getId());
            default -> { }
        }
    }

    private void markReservationConfirmed(Booking booking, String eventType) {
        BookingItemType type = switch (eventType) {
            case "FlightReserved" -> BookingItemType.FLIGHT;
            case "HotelReserved" -> BookingItemType.HOTEL;
            default -> BookingItemType.CAR;
        };
        booking.getItems().stream()
                .filter(item -> item.getType() == type)
                .forEach(item -> item.setStatus(BookingItemStatus.RESERVED));
        if (booking.getItems().stream().allMatch(item -> item.getStatus() == BookingItemStatus.RESERVED)) {
            booking.setStatus(BookingStatus.PAYMENT_PENDING);
            rabbitTemplate.convertAndSend(
                    RabbitConfig.EXCHANGE,
                    "payment.requested",
                    new EventEnvelope(UUID.randomUUID(), booking.getId(), "PaymentRequested",
                            Map.of("amount", booking.getTotalAmount(), "currency", booking.getCurrency())));
        }
    }
}

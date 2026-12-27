package com.travelbook.hotel_service.messaging;

import com.travelbook.hotel_service.dto.HotelReservationRequest;
import com.travelbook.hotel_service.entity.HotelReservation;
import com.travelbook.hotel_service.repository.HotelReservationRepository;
import com.travelbook.hotel_service.service.HotelService;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class HotelReservationListener {
    private final HotelService service;
    private final HotelReservationRepository reservations;
    private final RabbitTemplate rabbit;

    public HotelReservationListener(HotelService service, HotelReservationRepository reservations,
                                    RabbitTemplate rabbit) {
        this.service = service;
        this.reservations = reservations;
        this.rabbit = rabbit;
    }

    @RabbitListener(queues = "hotel.reservation.requests")
    public void onRequest(EventEnvelope request) {
        simulateSlowSupplier();
        HotelReservation reservation;
        try {
            // A redelivered request must not reserve a second room.
            List<HotelReservation> existing = reservations.findByBookingId(request.bookingId());
            reservation = existing.isEmpty() ? reserve(request) : existing.get(0);
        } catch (RuntimeException ex) {
            reply("hotel.reservation.failed", "HotelReservationFailed", request,
                    Map.of("reason", String.valueOf(ex.getMessage())));
            return;
        }
        reply("hotel.reserved", "HotelReserved", request, Map.of(
                "reservationId", reservation.getId().toString(),
                "price", reservation.getTotalPrice().toPlainString(),
                "currency", reservation.getCurrency()));
    }

    private HotelReservation reserve(EventEnvelope request) {
        Map<String, Object> p = request.payload();
        return service.reserve(new HotelReservationRequest(
                request.bookingId(),
                UUID.fromString((String) p.get("userId")),
                UUID.fromString((String) p.get("roomId")),
                LocalDate.parse((String) p.get("checkIn")),
                LocalDate.parse((String) p.get("checkOut")),
                ((Number) p.get("rooms")).intValue(),
                ((Number) p.get("guests")).intValue()));
    }

    // 0 by default. Set travelbook.supplier.delay-ms=10000 to act like a slow external supplier.
    @Value("${travelbook.supplier.delay-ms:0}")
    private long delayMs;

    private void simulateSlowSupplier() {
        if (delayMs <= 0) return;
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for the supplier", ex);
        }
    }

    private void reply(String routingKey, String type, EventEnvelope request, Map<String, Object> payload) {
        rabbit.convertAndSend(RabbitConfig.EXCHANGE, routingKey,
                new EventEnvelope(UUID.randomUUID(), request.bookingId(), type, payload));
    }
}

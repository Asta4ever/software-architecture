package com.travelbook.flight_service.messaging;

import com.travelbook.flight_service.dto.FlightReservationRequest;
import com.travelbook.flight_service.entity.FlightReservation;
import com.travelbook.flight_service.service.FlightService;
import java.util.Map;
import java.util.UUID;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class FlightReservationListener {
    private final FlightService service;
    private final RabbitTemplate rabbit;

    public FlightReservationListener(FlightService service, RabbitTemplate rabbit) {
        this.service = service;
        this.rabbit = rabbit;
    }

    @RabbitListener(queues = RabbitConfig.REQUEST_QUEUE)
    public void onRequest(EventEnvelope request) {
        simulateSlowSupplier();
        FlightReservation reservation;
        try {
            Map<String, Object> p = request.payload();
            // reserve() returns the existing reservation if this booking already has one.
            reservation = service.reserve(new FlightReservationRequest(
                    request.bookingId(),
                    UUID.fromString((String) p.get("userId")),
                    UUID.fromString((String) p.get("flightId")),
                    ((Number) p.get("seats")).intValue(),
                    (String) p.get("passengerName"),
                    (String) p.get("passengerEmail")));
        } catch (RuntimeException ex) {
            reply("flight.reservation.failed", "FlightReservationFailed", request,
                    Map.of("reason", String.valueOf(ex.getMessage())));
            return;
        }
        reply("flight.reserved", "FlightReserved", request, Map.of(
                "reservationId", reservation.getId().toString(),
                "price", reservation.getReservedPrice().toPlainString(),
                "currency", reservation.getCurrency()));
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

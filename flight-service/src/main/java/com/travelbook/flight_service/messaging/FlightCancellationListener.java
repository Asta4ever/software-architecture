package com.travelbook.flight_service.messaging;

import com.travelbook.flight_service.service.FlightService;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class FlightCancellationListener {
    private static final Logger log = LoggerFactory.getLogger(FlightCancellationListener.class);
    private final FlightService service;

    public FlightCancellationListener(FlightService service) {
        this.service = service;
    }

    @RabbitListener(queues = "flight.cancellation.requests")
    public void onCancellation(EventEnvelope request) {
        try {
            // Cancelling twice is harmless, so a redelivered message is safe.
            service.cancel(UUID.fromString((String) request.payload().get("reservationId")));
        } catch (RuntimeException ex) {
            if (!ex.getClass().getSimpleName().equals("ResourceNotFoundException")) throw ex;
            log.warn("No flight reservation to cancel for booking {}", request.bookingId());
        }
    }
}

package com.travelbook.hotel_service.messaging;

import com.travelbook.hotel_service.service.HotelService;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class HotelCancellationListener {
    private static final Logger log = LoggerFactory.getLogger(HotelCancellationListener.class);
    private final HotelService service;

    public HotelCancellationListener(HotelService service) {
        this.service = service;
    }

    @RabbitListener(queues = "hotel.cancellation.requests")
    public void onCancellation(EventEnvelope request) {
        try {
            // Cancelling twice is harmless, so a redelivered message is safe.
            service.cancel(UUID.fromString((String) request.payload().get("reservationId")));
        } catch (RuntimeException ex) {
            if (!ex.getClass().getSimpleName().equals("ResourceNotFoundException")) throw ex;
            log.warn("No hotel reservation to cancel for booking {}", request.bookingId());
        }
    }
}

package com.travelbook.car_service.messaging;

import com.travelbook.car_service.service.CarService;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class CarCancellationListener {
    private static final Logger log = LoggerFactory.getLogger(CarCancellationListener.class);
    private final CarService service;

    public CarCancellationListener(CarService service) {
        this.service = service;
    }

    @RabbitListener(queues = "car.cancellation.requests")
    public void onCancellation(EventEnvelope request) {
        try {
            // Cancelling twice is harmless, so a redelivered message is safe.
            service.cancel(UUID.fromString((String) request.payload().get("reservationId")));
        } catch (RuntimeException ex) {
            if (!ex.getClass().getSimpleName().equals("ResourceNotFoundException")) throw ex;
            log.warn("No car reservation to cancel for booking {}", request.bookingId());
        }
    }
}

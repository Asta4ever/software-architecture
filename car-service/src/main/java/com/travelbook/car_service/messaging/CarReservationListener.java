package com.travelbook.car_service.messaging;

import com.travelbook.car_service.dto.Dtos.CarReservationRequest;
import com.travelbook.car_service.entity.CarReservation;
import com.travelbook.car_service.repository.CarReservationRepository;
import com.travelbook.car_service.service.CarService;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class CarReservationListener {
    private final CarService service;
    private final CarReservationRepository reservations;
    private final RabbitTemplate rabbit;

    public CarReservationListener(CarService service, CarReservationRepository reservations,
                                  RabbitTemplate rabbit) {
        this.service = service;
        this.reservations = reservations;
        this.rabbit = rabbit;
    }

    @RabbitListener(queues = "car.reservation.requests")
    public void onRequest(EventEnvelope request) {
        simulateSlowSupplier();
        CarReservation reservation;
        try {
            // A redelivered request must not reserve a second car.
            List<CarReservation> existing = reservations.findByBookingId(request.bookingId());
            reservation = existing.isEmpty() ? reserve(request) : existing.get(0);
        } catch (RuntimeException ex) {
            reply("car.reservation.failed", "CarReservationFailed", request,
                    Map.of("reason", String.valueOf(ex.getMessage())));
            return;
        }
        reply("car.reserved", "CarReserved", request, Map.of(
                "reservationId", reservation.getId().toString(),
                "price", reservation.getTotalPrice().toPlainString(),
                "currency", reservation.getCurrency()));
    }

    private CarReservation reserve(EventEnvelope request) {
        Map<String, Object> p = request.payload();
        return service.reserve(new CarReservationRequest(
                request.bookingId(),
                UUID.fromString((String) p.get("userId")),
                UUID.fromString((String) p.get("carId")),
                LocalDate.parse((String) p.get("pickupDate")),
                LocalDate.parse((String) p.get("returnDate")),
                (String) p.get("pickupLocation"),
                (String) p.get("returnLocation")));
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

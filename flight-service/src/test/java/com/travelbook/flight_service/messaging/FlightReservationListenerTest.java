package com.travelbook.flight_service.messaging;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.travelbook.flight_service.entity.FlightReservation;
import com.travelbook.flight_service.service.FlightService;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

class FlightReservationListenerTest {
    private final FlightService service = mock(FlightService.class);
    private final RabbitTemplate rabbit = mock(RabbitTemplate.class);
    private final FlightReservationListener listener = new FlightReservationListener(service, rabbit);
    private final EventEnvelope request = new EventEnvelope(UUID.randomUUID(), UUID.randomUUID(),
            "FlightReservationRequested", Map.of("userId", UUID.randomUUID().toString(),
                    "flightId", UUID.randomUUID().toString(), "seats", 2, "passengerName", "Test Passenger"));

    private EventEnvelope reply(String routingKey) {
        ArgumentCaptor<EventEnvelope> sent = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(rabbit).convertAndSend(eq(RabbitConfig.EXCHANGE), eq(routingKey), sent.capture());
        return sent.getValue();
    }

    @Test
    void repliesWithTheSupplierPrice() {
        FlightReservation reservation = new FlightReservation();
        reservation.setId(UUID.randomUUID());
        reservation.setReservedPrice(new BigDecimal("200.00"));
        reservation.setCurrency("EUR");
        when(service.reserve(any())).thenReturn(reservation);

        listener.onRequest(request);

        assertEquals("200.00", reply("flight.reserved").payload().get("price"));
    }

    @Test
    void repliesFailedWhenNoSeatIsLeft() {
        when(service.reserve(any())).thenThrow(new IllegalArgumentException("Not enough seats available"));

        listener.onRequest(request);

        assertEquals("FlightReservationFailed", reply("flight.reservation.failed").eventType());
    }

    // Booking sends its own class name in the header: the listener's parameter type must win.
    @Test
    void readsAMessageSentByAnotherService() throws Exception {
        MessageProperties properties = new MessageProperties();
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        properties.setHeader("__TypeId__", "com.travelbook.booking_service.messaging.EventEnvelope");
        Method method = FlightReservationListener.class.getMethod("onRequest", EventEnvelope.class);
        properties.setInferredArgumentType(method.getGenericParameterTypes()[0]);
        String json = "{\"eventId\":\"" + UUID.randomUUID() + "\",\"bookingId\":\"" + UUID.randomUUID()
                + "\",\"eventType\":\"FlightReservationRequested\",\"payload\":{\"seats\":1}}";

        Object decoded = new RabbitConfig().messageConverter()
                .fromMessage(new Message(json.getBytes(), properties));

        assertInstanceOf(EventEnvelope.class, decoded);
    }
}

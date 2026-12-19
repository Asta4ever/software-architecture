package com.travelbook.flight_service.messaging;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;

class RabbitJsonMessageConverterTest {
    @Test
    void serializesAndDeserializesJsonPayload() {
        Jackson2JsonMessageConverter converter = new RabbitConfig().messageConverter();
        Map<String, Object> payload = Map.of("eventType", "FlightReservationRequested", "flightId", "test-id");
        Message message = converter.toMessage(payload, new MessageProperties());
        Object decoded = converter.fromMessage(message);
        assertEquals(MessageProperties.CONTENT_TYPE_JSON, message.getMessageProperties().getContentType());
        assertInstanceOf(Map.class, decoded);
        assertEquals(payload, decoded);
    }
}

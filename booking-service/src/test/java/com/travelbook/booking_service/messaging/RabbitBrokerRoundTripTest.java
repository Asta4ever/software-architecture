package com.travelbook.booking_service.messaging;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

class RabbitBrokerRoundTripTest {

    @Test
    void routesJsonMessageThroughRabbitMq() {
        String host = System.getenv().getOrDefault("RABBITMQ_HOST", "localhost");
        int port = Integer.parseInt(System.getenv().getOrDefault("RABBITMQ_PORT", "5672"));
        String username = System.getenv().getOrDefault("RABBITMQ_USERNAME", "travelbook");
        String password = System.getenv().getOrDefault("RABBITMQ_PASSWORD", "travelbook123");
        String queueName = "travelbook.rabbit-test." + UUID.randomUUID();

        CachingConnectionFactory connectionFactory = new CachingConnectionFactory(host, port);
        connectionFactory.setUsername(username);
        connectionFactory.setPassword(password);
        RabbitAdmin admin = new RabbitAdmin(connectionFactory);
        boolean queueDeclared = false;

        try {
            TopicExchange exchange = new RabbitConfig().exchange();
            Queue queue = QueueBuilder.nonDurable(queueName).exclusive().autoDelete().build();
            Binding binding = BindingBuilder.bind(queue).to(exchange).with("trip.rabbit-test");

            admin.declareExchange(exchange);
            admin.declareQueue(queue);
            queueDeclared = true;
            admin.declareBinding(binding);

            RabbitTemplate template = new RabbitTemplate(connectionFactory);
            template.setMessageConverter(new RabbitConfig().converter());
            Map<String, Object> payload = Map.of("bookingId", UUID.randomUUID().toString());
            template.convertAndSend(exchange.getName(), "trip.rabbit-test", payload);

            Object received = template.receiveAndConvert(queueName, 5000);
            assertInstanceOf(Map.class, received);
            assertEquals(payload, received);
        } finally {
            if (queueDeclared) {
                admin.deleteQueue(queueName);
            }
            connectionFactory.destroy();
        }
    }
}

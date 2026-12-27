package com.travelbook.hotel_service.messaging;

import java.util.ArrayList;
import java.util.List;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {
    public static final String EXCHANGE = "travelbook.events";
    public static final String DEAD_LETTER_EXCHANGE = "travelbook.dlx";

    @Bean
    TopicExchange exchange() {
        return ExchangeBuilder.topicExchange(EXCHANGE).durable(true).build();
    }

    @Bean
    Queue queue() {
        return work("hotel.reservation.requests");
    }

    @Bean
    Binding queueBinding() {
        return BindingBuilder.bind(queue()).to(exchange()).with("hotel.reservation.requested");
    }

    @Bean
    Queue cancellationQueue() {
        return work("hotel.cancellation.requests");
    }

    @Bean
    Binding cancellationQueueBinding() {
        return BindingBuilder.bind(cancellationQueue()).to(exchange()).with("hotel.cancellation.requested");
    }

    // A message still failing after the retries lands in "<queue>.dlq".
    @Bean
    Declarables deadLetterQueues() {
        DirectExchange dead = new DirectExchange(DEAD_LETTER_EXCHANGE, true, false);
        List<Declarable> declarables = new ArrayList<>(List.of(dead));
        for (String name : new String[] {"hotel.reservation.requests", "hotel.cancellation.requests"}) {
            Queue queue = QueueBuilder.durable(name + ".dlq").build();
            declarables.add(queue);
            declarables.add(BindingBuilder.bind(queue).to(dead).with(name));
        }
        return new Declarables(declarables);
    }

    private static Queue work(String name) {
        return QueueBuilder.durable(name)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(name)
                .build();
    }

    @Bean
    Jackson2JsonMessageConverter converter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, Jackson2JsonMessageConverter converter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(converter);
        return template;
    }
}

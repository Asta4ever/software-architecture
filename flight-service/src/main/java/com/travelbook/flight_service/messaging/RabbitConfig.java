package com.travelbook.flight_service.messaging;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {
    public static final String EXCHANGE = "travelbook.events";
    public static final String REQUEST_QUEUE = "flight.reservation.requests";
    public static final String DLQ = "flight.reservation.requests.dlq";

    @Bean
    TopicExchange travelbookExchange() {
        return ExchangeBuilder.topicExchange(EXCHANGE).durable(true).build();
    }

    @Bean
    Queue flightRequestQueue() {
        return QueueBuilder.durable(REQUEST_QUEUE)
                .withArgument("x-dead-letter-exchange", EXCHANGE)
                .withArgument("x-dead-letter-routing-key", "flight.reservation.failed")
                .build();
    }

    @Bean
    Queue flightDlq() {
        return QueueBuilder.durable(DLQ).build();
    }

    @Bean
    Binding flightRequestBinding(Queue flightRequestQueue, TopicExchange travelbookExchange) {
        return BindingBuilder.bind(flightRequestQueue).to(travelbookExchange)
                .with("flight.reservation.requested");
    }

    @Bean
    Binding flightDlqBinding(Queue flightDlq, TopicExchange travelbookExchange) {
        return BindingBuilder.bind(flightDlq).to(travelbookExchange)
                .with("flight.reservation.failed");
    }

    @Bean
    Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory,
                                  Jackson2JsonMessageConverter converter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(converter);
        return template;
    }

    @Bean
    Queue cancellationQueue() {
        return QueueBuilder.durable("flight.cancellation.requests").build();
    }

    @Bean
    Binding cancellationBinding(TopicExchange travelbookExchange) {
        return BindingBuilder.bind(cancellationQueue()).to(travelbookExchange).with("flight.cancellation.requested");
    }
}

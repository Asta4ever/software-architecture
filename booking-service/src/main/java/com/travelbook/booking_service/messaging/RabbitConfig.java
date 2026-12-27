package com.travelbook.booking_service.messaging;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.*;

@Configuration
public class RabbitConfig {
 public static final String EXCHANGE="travelbook.events";
 @Bean TopicExchange exchange(){return ExchangeBuilder.topicExchange(EXCHANGE).durable(true).build();}
 @Bean Queue bookingEvents(){return QueueBuilder.durable("booking.events.queue")
  .withArgument("x-dead-letter-exchange",EXCHANGE).withArgument("x-dead-letter-routing-key","booking.events.dlq").build();}
 @Bean Queue bookingDlq(){return QueueBuilder.durable("booking.events.dlq").build();}
 @Bean Binding binding(Queue bookingEvents,TopicExchange exchange){return BindingBuilder.bind(bookingEvents).to(exchange).with("trip.#");}
 @Bean Binding flightReservedBinding(Queue bookingEvents,TopicExchange exchange){return BindingBuilder.bind(bookingEvents).to(exchange).with("flight.reserved");}
 @Bean Binding flightFailedBinding(Queue bookingEvents,TopicExchange exchange){return BindingBuilder.bind(bookingEvents).to(exchange).with("flight.reservation.failed");}
 @Bean Binding hotelReservedBinding(Queue bookingEvents,TopicExchange exchange){return BindingBuilder.bind(bookingEvents).to(exchange).with("hotel.reserved");}
 @Bean Binding hotelFailedBinding(Queue bookingEvents,TopicExchange exchange){return BindingBuilder.bind(bookingEvents).to(exchange).with("hotel.reservation.failed");}
 @Bean Binding carReservedBinding(Queue bookingEvents,TopicExchange exchange){return BindingBuilder.bind(bookingEvents).to(exchange).with("car.reserved");}
 @Bean Binding carFailedBinding(Queue bookingEvents,TopicExchange exchange){return BindingBuilder.bind(bookingEvents).to(exchange).with("car.reservation.failed");}
 @Bean Binding paymentBinding(Queue bookingEvents,TopicExchange exchange){return BindingBuilder.bind(bookingEvents).to(exchange).with("payment.completed");}
 @Bean Binding paymentFailedBinding(Queue bookingEvents,TopicExchange exchange){return BindingBuilder.bind(bookingEvents).to(exchange).with("payment.failed");}
 @Bean Binding dlqBinding(Queue bookingDlq,TopicExchange exchange){return BindingBuilder.bind(bookingDlq).to(exchange).with("booking.events.dlq");}
 @Bean Jackson2JsonMessageConverter converter(){return new Jackson2JsonMessageConverter();}
 @Bean RabbitTemplate rabbitTemplate(ConnectionFactory c,Jackson2JsonMessageConverter converter){RabbitTemplate t=new RabbitTemplate(c);t.setMessageConverter(converter);return t;}
}

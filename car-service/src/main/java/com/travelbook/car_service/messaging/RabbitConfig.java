package com.travelbook.car_service.messaging;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.*;
@Configuration
public class RabbitConfig {
 public static final String EXCHANGE="travelbook.events";
 @Bean TopicExchange exchange(){return ExchangeBuilder.topicExchange(EXCHANGE).durable(true).build();}
 @Bean Queue queue(){return QueueBuilder.durable("car.reservation.requests")
  .withArgument("x-dead-letter-exchange",EXCHANGE).withArgument("x-dead-letter-routing-key","car.reservation.failed").build();}
 @Bean Binding binding(Queue queue,TopicExchange exchange){return BindingBuilder.bind(queue).to(exchange).with("car.reservation.requested");}
 @Bean Jackson2JsonMessageConverter converter(){return new Jackson2JsonMessageConverter();}
 @Bean RabbitTemplate rabbitTemplate(ConnectionFactory c,Jackson2JsonMessageConverter converter){RabbitTemplate t=new RabbitTemplate(c);t.setMessageConverter(converter);return t;}

    @Bean
    Queue cancellationQueue() {
        return QueueBuilder.durable("car.cancellation.requests").build();
    }

    @Bean
    Binding cancellationBinding(TopicExchange exchange) {
        return BindingBuilder.bind(cancellationQueue()).to(exchange).with("car.cancellation.requested");
    }
}

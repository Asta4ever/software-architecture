package com.travelbook.payment_service.messaging;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.*;
@Configuration
public class RabbitConfig {
 public static final String EXCHANGE="travelbook.events";
 @Bean TopicExchange exchange(){return ExchangeBuilder.topicExchange(EXCHANGE).durable(true).build();}
 @Bean Queue queue(){return QueueBuilder.durable("payment.requests")
  .withArgument("x-dead-letter-exchange",EXCHANGE).withArgument("x-dead-letter-routing-key","payment.failed").build();}
 @Bean Binding binding(Queue queue,TopicExchange exchange){return BindingBuilder.bind(queue).to(exchange).with("payment.requested");}
 @Bean Jackson2JsonMessageConverter converter(){return new Jackson2JsonMessageConverter();}
 @Bean RabbitTemplate rabbitTemplate(ConnectionFactory c,Jackson2JsonMessageConverter converter){RabbitTemplate t=new RabbitTemplate(c);t.setMessageConverter(converter);return t;}
 @Bean Queue refundQueue(){return QueueBuilder.durable("payment.refunds").build();}
 @Bean Binding refundBinding(TopicExchange exchange){return BindingBuilder.bind(refundQueue()).to(exchange).with("payment.refund.requested");}
}

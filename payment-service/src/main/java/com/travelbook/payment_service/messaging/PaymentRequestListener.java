package com.travelbook.payment_service.messaging;

import com.travelbook.payment_service.dto.Dtos.PaymentRequest;
import com.travelbook.payment_service.dto.Dtos.PaymentResponse;
import com.travelbook.payment_service.enums.PaymentMethod;
import com.travelbook.payment_service.service.PaymentService;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class PaymentRequestListener {
    private final PaymentService service;
    private final RabbitTemplate rabbit;

    public PaymentRequestListener(PaymentService service, RabbitTemplate rabbit) {
        this.service = service;
        this.rabbit = rabbit;
    }

    @RabbitListener(queues = "payment.requests")
    public void onRequest(EventEnvelope request) {
        PaymentResponse payment;
        try {
            Map<String, Object> p = request.payload();
            // One key per booking: a trip can never be charged twice.
            payment = service.create(new PaymentRequest(
                    request.bookingId(),
                    new BigDecimal((String) p.get("amount")),
                    (String) p.get("currency"),
                    PaymentMethod.CARD,
                    "booking-" + request.bookingId()));
        } catch (RuntimeException ex) {
            reply("payment.failed", "PaymentFailed", request,
                    Map.of("reason", String.valueOf(ex.getMessage())));
            return;
        }
        reply("payment.completed", "PaymentCompleted", request,
                Map.of("paymentId", payment.id().toString()));
    }

    private void reply(String routingKey, String type, EventEnvelope request, Map<String, Object> payload) {
        rabbit.convertAndSend(RabbitConfig.EXCHANGE, routingKey,
                new EventEnvelope(UUID.randomUUID(), request.bookingId(), type, payload));
    }
}

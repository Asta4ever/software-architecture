package com.travelbook.payment_service.messaging;

import com.travelbook.payment_service.dto.Dtos.RefundRequest;
import com.travelbook.payment_service.enums.PaymentStatus;
import com.travelbook.payment_service.service.PaymentService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class PaymentRefundListener {
    private final PaymentService service;

    public PaymentRefundListener(PaymentService service) {
        this.service = service;
    }

    @RabbitListener(queues = "payment.refunds")
    public void onRefund(EventEnvelope request) {
        // Only completed payments are refunded, so a redelivered message refunds nothing twice.
        service.byBooking(request.bookingId()).stream()
                .filter(payment -> payment.getStatus() == PaymentStatus.COMPLETED)
                .forEach(payment -> service.refund(payment.getId(),
                        new RefundRequest(payment.getAmount(), "Trip cancelled")));
    }
}

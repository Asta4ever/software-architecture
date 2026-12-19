package com.travelbook.payment_service;

import static org.junit.jupiter.api.Assertions.*;

import com.travelbook.payment_service.entity.*;
import com.travelbook.payment_service.enums.*;
import com.travelbook.payment_service.repository.*;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
class DatabaseEntityMappingTest {
    @Autowired private ExchangeRateRepository exchangeRates;
    @Autowired private PaymentRepository payments;
    @Autowired private RefundRepository refunds;
    @Autowired private TransactionRepository transactions;

    @Test
    @Transactional
    void persistsExchangeRatePaymentRefundAndTransaction() {
        String suffix = UUID.randomUUID().toString().substring(0, 2).toUpperCase();
        ExchangeRate rate = new ExchangeRate();
        rate.setBaseCurrency("X" + suffix);
        rate.setTargetCurrency("Y" + suffix);
        rate.setRate(new BigDecimal("1.23456789"));
        rate = exchangeRates.saveAndFlush(rate);
        assertEquals(rate.getId(), exchangeRates.findById(rate.getId()).orElseThrow().getId());

        Payment payment = new Payment();
        payment.setBookingId(UUID.randomUUID());
        payment.setAmount(new BigDecimal("25.00"));
        payment.setCurrency("EUR");
        payment.setPaymentMethod(PaymentMethod.CARD);
        payment.setStatus(PaymentStatus.COMPLETED);
        payment = payments.saveAndFlush(payment);

        Transaction transaction = new Transaction();
        transaction.setPayment(payment);
        transaction.setTransactionReference(UUID.randomUUID().toString());
        transaction.setAmount(payment.getAmount());
        transaction.setCurrency(payment.getCurrency());
        transaction.setStatus(TransactionStatus.SUCCESS);
        transaction = transactions.saveAndFlush(transaction);
        assertEquals(payment.getId(), transactions.findById(transaction.getId()).orElseThrow().getPayment().getId());

        Refund refund = new Refund();
        refund.setPayment(payment);
        refund.setAmount(new BigDecimal("5.00"));
        refund.setCurrency(payment.getCurrency());
        refund.setStatus(RefundStatus.COMPLETED);
        refund = refunds.saveAndFlush(refund);
        assertEquals(payment.getId(), refunds.findById(refund.getId()).orElseThrow().getPayment().getId());

        refunds.delete(refund);
        transactions.delete(transaction);
        payments.delete(payment);
        exchangeRates.delete(rate);
        exchangeRates.flush();
    }
}

package com.travelbook.payment_service.service;
import com.travelbook.payment_service.dto.Dtos.*;
import com.travelbook.payment_service.entity.*;
import com.travelbook.payment_service.enums.*;
import com.travelbook.payment_service.repository.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {
 private final PaymentRepository payments;
 private final TransactionRepository transactions;
 private final RefundRepository refunds;
 private final ExchangeRateRepository rates;
 public PaymentService(PaymentRepository payments,TransactionRepository transactions,RefundRepository refunds,ExchangeRateRepository rates){
  this.payments=payments;this.transactions=transactions;this.refunds=refunds;this.rates=rates;
 }
 @Transactional
 public PaymentResponse create(PaymentRequest r){
  Optional<Transaction> existing=transactions.findByTransactionReference(r.idempotencyKey());
  if(existing.isPresent()) return toResponse(existing.get().getPayment());
  Payment p=new Payment();
  p.setBookingId(r.bookingId());p.setAmount(r.amount());p.setCurrency(r.currency().toUpperCase(Locale.ROOT));
  p.setPaymentMethod(r.paymentMethod());p.setIdempotencyKey(r.idempotencyKey());p.setStatus(PaymentStatus.PROCESSING);
  p=payments.save(p);
  // Simulated gateway: no real banking operation is performed.
  p.setStatus(PaymentStatus.COMPLETED);
  p=payments.save(p);
  Transaction t=new Transaction();t.setPayment(p);t.setType("CHARGE");t.setTransactionReference(r.idempotencyKey());t.setAmount(p.getAmount());t.setCurrency(p.getCurrency());t.setStatus(TransactionStatus.SUCCESS);transactions.save(t);
  return toResponse(p);
 }
 @Transactional(readOnly=true) public Payment get(UUID id){return payments.findById(id).orElseThrow(()->new IllegalArgumentException("Payment not found")); }
 @Transactional(readOnly=true) public List<Payment> byBooking(UUID bookingId){return payments.findByBookingId(bookingId);}
 @Transactional(readOnly=true) public List<Transaction> transactions(UUID paymentId){if(!payments.existsById(paymentId))throw new IllegalArgumentException("Payment not found");return transactions.findByPaymentId(paymentId);}
 @Transactional(readOnly=true) public List<ExchangeRate> exchangeRates(){return rates.findAll();}
 @Transactional public Refund refund(UUID id,RefundRequest r){
  Payment p=payments.findById(id).orElseThrow(()->new IllegalArgumentException("Payment not found"));
  if(p.getStatus()!=PaymentStatus.COMPLETED)throw new IllegalStateException("Only completed payments can be refunded");
  if(r.amount().compareTo(p.getAmount())>0)throw new IllegalArgumentException("Refund amount exceeds payment amount");
  Refund refund=new Refund();refund.setPayment(p);refund.setAmount(r.amount());refund.setCurrency(p.getCurrency());refund.setReason(r.reason());refund.setStatus(RefundStatus.COMPLETED);refunds.save(refund);
  p.setStatus(PaymentStatus.REFUNDED);
  return refund;
 }
 private PaymentResponse toResponse(Payment p){return new PaymentResponse(p.getId(),p.getBookingId(),p.getAmount(),p.getCurrency(),p.getStatus().name(),p.getPaymentMethod().name());}
}

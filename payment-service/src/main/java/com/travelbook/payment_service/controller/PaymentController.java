package com.travelbook.payment_service.controller;
import com.travelbook.payment_service.dto.Dtos.*;
import com.travelbook.payment_service.entity.*;
import com.travelbook.payment_service.service.PaymentService;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
@RestController
public class PaymentController {
 private final PaymentService service;
 public PaymentController(PaymentService service){this.service=service;}
 @PostMapping("/api/payments") public ResponseEntity<PaymentResponse> create(@Valid @RequestBody PaymentRequest r){return ResponseEntity.status(HttpStatus.CREATED).body(service.create(r));}
 @GetMapping("/api/payments/{id}") public Payment get(@PathVariable UUID id){return service.get(id);}
 @GetMapping("/api/payments/booking/{bookingId}") public List<Payment> byBooking(@PathVariable UUID bookingId){return service.byBooking(bookingId);}
 @PostMapping("/api/payments/{id}/refund") public Refund refund(@PathVariable UUID id,@Valid @RequestBody RefundRequest r){return service.refund(id,r);}
 @GetMapping("/api/payments/{id}/transactions") public List<Transaction> transactions(@PathVariable UUID id){return service.transactions(id);}
 @GetMapping("/api/exchange-rates") public List<ExchangeRate> exchangeRates(){return service.exchangeRates();}
}

package com.travelbook.payment_service.dto;
import com.travelbook.payment_service.enums.PaymentMethod;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.UUID;
public class Dtos {
 public record PaymentRequest(@NotNull UUID bookingId,@NotNull @DecimalMin("0.01") BigDecimal amount,
  @NotBlank @Size(min=3,max=3) String currency,@NotNull PaymentMethod paymentMethod,@NotBlank String idempotencyKey){}
 public record RefundRequest(@NotNull @DecimalMin("0.01") BigDecimal amount,@NotBlank String reason){}
 public record PaymentResponse(UUID id,UUID bookingId,BigDecimal amount,String currency,String status,String paymentMethod){}
}

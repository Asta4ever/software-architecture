package com.travelbook.payment_service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.travelbook.payment_service.enums.PaymentMethod;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.UUID;
public class Dtos {
 public record PaymentRequest(@NotNull @Schema(example = "22222222-2222-2222-2222-222222222222") UUID bookingId,@NotNull @DecimalMin("0.01") @Schema(example = "180") BigDecimal amount,
  @NotBlank @Size(min=3,max=3) @Schema(example = "EUR") String currency,@NotNull @Schema(example = "CARD") PaymentMethod paymentMethod,@NotBlank @Schema(example = "payment-example-1") String idempotencyKey){}
 public record RefundRequest(@NotNull @DecimalMin("0.01") @Schema(example = "50") BigDecimal amount,@NotBlank @Schema(example = "Trip cancelled") String reason){}
 public record PaymentResponse(UUID id,UUID bookingId,BigDecimal amount,String currency,String status,String paymentMethod){}
}

package com.travelbook.car_service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
public class Dtos {
 public record CarRequest(@NotBlank @Schema(example = "Kia") String brand,@NotBlank @Schema(example = "Picanto") String model,@NotBlank @Schema(example = "economy") String category,@NotBlank @Schema(example = "Tunis") String city,
  @Schema(example = "Tunis Airport") String pickupLocation,@Schema(example = "Tunis Airport") String returnLocation,@NotNull @DecimalMin("0.01") @Schema(example = "30") BigDecimal pricePerDay,
  @Size(min=3,max=3) @Schema(example = "EUR") String currency){}
 public record CarResponse(UUID id,String brand,String model,String category,String city,String pickupLocation,String returnLocation,BigDecimal pricePerDay,boolean available){}
 public record CarReservationRequest(@NotNull @Schema(example = "22222222-2222-2222-2222-222222222222") UUID bookingId,@Schema(example = "11111111-1111-1111-1111-111111111111") UUID userId,@NotNull @Schema(example = "c0000000-0000-0000-0000-000000000001") UUID carId,@NotNull @Schema(example = "2027-08-02") LocalDate pickupDate,@NotNull @Schema(example = "2027-08-06") LocalDate returnDate,@Schema(example = "Paris Airport") String pickupLocation,@Schema(example = "Paris Airport") String returnLocation){}
}

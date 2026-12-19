package com.travelbook.car_service.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
public class Dtos {
 public record CarRequest(@NotBlank String brand,@NotBlank String model,@NotBlank String category,@NotBlank String city,
  String pickupLocation,String returnLocation,@NotNull @DecimalMin("0.01") BigDecimal pricePerDay,
  @Size(min=3,max=3) String currency){}
 public record CarResponse(UUID id,String brand,String model,String category,String city,String pickupLocation,String returnLocation,BigDecimal pricePerDay,boolean available){}
 public record CarReservationRequest(@NotNull UUID bookingId,UUID userId,@NotNull UUID carId,@NotNull LocalDate pickupDate,@NotNull LocalDate returnDate,String pickupLocation,String returnLocation){}
}

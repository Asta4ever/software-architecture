package com.travelbook.booking_service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.travelbook.booking_service.enums.BookingItemType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
public class BookingDtos {
 // expectedPrice is the total shown to the customer. The amount charged always comes from the supplier.
 public record FlightSelection(@NotNull @Schema(example = "f0000000-0000-0000-0000-000000000001") UUID flightId,@NotNull @Min(1) @Schema(example = "1") Integer seats,
   @NotBlank @Size(max=150) @Schema(example = "Amine Trabelsi") String passengerName,@Email @Size(max=150) @Schema(example = "amine@example.com") String passengerEmail,
   @NotNull @DecimalMin("0.01") @Schema(example = "180") BigDecimal expectedPrice){}
 public record HotelSelection(@NotNull @Schema(example = "a0000000-0000-0000-0000-000000000001") UUID roomId,@NotNull @Schema(example = "2027-08-02") LocalDate checkIn,@NotNull @Schema(example = "2027-08-06") LocalDate checkOut,
   @NotNull @Min(1) @Schema(example = "1") Integer rooms,@NotNull @Min(1) @Schema(example = "2") Integer guests,
   @NotNull @DecimalMin("0.01") @Schema(example = "440") BigDecimal expectedPrice){}
 public record CarSelection(@NotNull @Schema(example = "c0000000-0000-0000-0000-000000000001") UUID carId,@NotNull @Schema(example = "2027-08-02") LocalDate pickupDate,@NotNull @Schema(example = "2027-08-06") LocalDate returnDate,
   @Schema(example = "Paris Airport") String pickupLocation,@Schema(example = "Paris Airport") String returnLocation,@NotNull @DecimalMin("0.01") @Schema(example = "140") BigDecimal expectedPrice){}
 public record CreateBookingRequest(@NotNull @Schema(example = "11111111-1111-1111-1111-111111111111") UUID userId,@Size(min=3,max=3) @Schema(example = "EUR") String currency,
   @NotNull @Valid FlightSelection flight,@NotNull @Valid HotelSelection hotel,@NotNull @Valid CarSelection car){}
 public record BookingResponse(UUID id,UUID userId,String status,BigDecimal totalAmount,String currency,String failureReason,List<BookingItemResponse> items){}
 public record BookingItemResponse(UUID id,BookingItemType type,UUID referenceId,BigDecimal price,String status,UUID providerReservationId){}
}

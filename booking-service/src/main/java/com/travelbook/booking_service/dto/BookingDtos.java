package com.travelbook.booking_service.dto;
import com.travelbook.booking_service.enums.BookingItemType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
public class BookingDtos {
 // expectedPrice is the total shown to the customer. The amount charged always comes from the supplier.
 public record FlightSelection(@NotNull UUID flightId,@NotNull @Min(1) Integer seats,
   @NotBlank @Size(max=150) String passengerName,@Email @Size(max=150) String passengerEmail,
   @NotNull @DecimalMin("0.01") BigDecimal expectedPrice){}
 public record HotelSelection(@NotNull UUID roomId,@NotNull LocalDate checkIn,@NotNull LocalDate checkOut,
   @NotNull @Min(1) Integer rooms,@NotNull @Min(1) Integer guests,
   @NotNull @DecimalMin("0.01") BigDecimal expectedPrice){}
 public record CarSelection(@NotNull UUID carId,@NotNull LocalDate pickupDate,@NotNull LocalDate returnDate,
   String pickupLocation,String returnLocation,@NotNull @DecimalMin("0.01") BigDecimal expectedPrice){}
 public record CreateBookingRequest(@NotNull UUID userId,@Size(min=3,max=3) String currency,
   @NotNull @Valid FlightSelection flight,@NotNull @Valid HotelSelection hotel,@NotNull @Valid CarSelection car){}
 public record BookingResponse(UUID id,UUID userId,String status,BigDecimal totalAmount,String currency,String failureReason,List<BookingItemResponse> items){}
 public record BookingItemResponse(UUID id,BookingItemType type,UUID referenceId,BigDecimal price,String status,UUID providerReservationId){}
}

package com.travelbook.booking_service.dto;
import com.travelbook.booking_service.enums.BookingItemType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.*;
public class BookingDtos {
 public record BookingItemRequest(@NotNull BookingItemType type,@NotNull UUID referenceId,@Min(1) Integer quantity,@NotNull @DecimalMin("0.01") BigDecimal unitPrice){}
 public record CreateBookingRequest(@NotNull UUID userId,@Size(max=3) String currency,@NotEmpty @Valid List<BookingItemRequest> items){}
 public record BookingResponse(UUID id,UUID userId,String status,BigDecimal totalAmount,String currency,List<BookingItemResponse> items){}
 public record BookingItemResponse(UUID id,BookingItemType type,UUID referenceId,Integer quantity,BigDecimal unitPrice,String status,UUID providerReservationId){}
}

package com.travelbook.hotel_service.dto;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.UUID;

public record HotelReservationRequest(@NotNull UUID bookingId, UUID userId,@NotNull UUID roomId,
                                      @NotNull LocalDate checkIn,@NotNull LocalDate checkOut,
                                      @NotNull @Min(1) Integer rooms,@NotNull @Min(1) Integer guests) {}

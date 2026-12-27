package com.travelbook.hotel_service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.UUID;

public record HotelReservationRequest(@NotNull @Schema(example = "22222222-2222-2222-2222-222222222222") UUID bookingId, @Schema(example = "11111111-1111-1111-1111-111111111111") UUID userId,@NotNull @Schema(example = "a0000000-0000-0000-0000-000000000001") UUID roomId,
                                      @NotNull @Schema(example = "2027-08-02") LocalDate checkIn,@NotNull @Schema(example = "2027-08-06") LocalDate checkOut,
                                      @NotNull @Min(1) @Schema(example = "1") Integer rooms,@NotNull @Min(1) @Schema(example = "2") Integer guests) {}

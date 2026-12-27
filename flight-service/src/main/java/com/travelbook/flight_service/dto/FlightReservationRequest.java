package com.travelbook.flight_service.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record FlightReservationRequest(
        @NotNull @Schema(example = "22222222-2222-2222-2222-222222222222") UUID bookingId,
        @Schema(example = "11111111-1111-1111-1111-111111111111") UUID userId,
        @NotNull @Schema(example = "f0000000-0000-0000-0000-000000000001") UUID flightId,
        @NotNull @Min(1) @Schema(example = "1") Integer seats,
        @NotBlank @Size(max = 150) @Schema(example = "Amine Trabelsi") String passengerName,
        @Email @Size(max = 150) @Schema(example = "amine@example.com") String passengerEmail
) {}

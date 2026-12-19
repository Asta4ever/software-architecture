package com.travelbook.flight_service.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record FlightReservationRequest(
        @NotNull UUID bookingId,
        UUID userId,
        @NotNull UUID flightId,
        @NotNull @Min(1) Integer seats,
        @NotBlank @Size(max = 150) String passengerName,
        @Email @Size(max = 150) String passengerEmail
) {}

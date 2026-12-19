package com.travelbook.flight_service.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

public record FlightRequest(
        @NotBlank String airline,
        @NotBlank String flightNumber,
        @NotBlank String departureCity,
        @NotBlank String destination,
        @NotNull LocalDate departureDate,
        @NotNull LocalTime departureTime,
        @NotNull LocalDate arrivalDate,
        @NotNull LocalTime arrivalTime,
        @NotNull @Min(1) Integer totalSeats,
        @NotNull @DecimalMin("0.01") BigDecimal price,
        @NotBlank @Size(min = 3, max = 3) String currency
) {}

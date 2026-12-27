package com.travelbook.flight_service.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

public record FlightRequest(
        @NotBlank @Schema(example = "Tunisair") String airline,
        @NotBlank @Schema(example = "TU720") String flightNumber,
        @NotBlank @Schema(example = "Tunis") String departureCity,
        @NotBlank @Schema(example = "Paris") String destination,
        @NotNull @Schema(example = "2027-07-10") LocalDate departureDate,
        @NotNull @Schema(example = "08:30") LocalTime departureTime,
        @NotNull @Schema(example = "2027-07-10") LocalDate arrivalDate,
        @NotNull @Schema(example = "11:00") LocalTime arrivalTime,
        @NotNull @Min(1) @Schema(example = "100") Integer totalSeats,
        @NotNull @DecimalMin("0.01") @Schema(example = "180") BigDecimal price,
        @NotBlank @Size(min = 3, max = 3) @Schema(example = "EUR") String currency
) {}

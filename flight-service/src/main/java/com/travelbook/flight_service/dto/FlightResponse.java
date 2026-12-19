package com.travelbook.flight_service.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record FlightResponse(UUID id, String airline, String flightNumber, String departureCity,
                             String destination, LocalDate departureDate, LocalTime departureTime,
                             Integer availableSeats, Integer totalSeats, BigDecimal price) {}

package com.travelbook.flight_service.controller;

import com.travelbook.flight_service.dto.*;
import com.travelbook.flight_service.entity.FlightReservation;
import com.travelbook.flight_service.service.FlightService;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/flights")
public class FlightController {
    private final FlightService service;

    public FlightController(FlightService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<FlightResponse> create(@Valid @RequestBody FlightRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }
    @GetMapping
    public Page<FlightResponse> list(Pageable pageable) { return service.list(pageable); }
    @GetMapping("/{id}")
    public FlightResponse get(@PathVariable UUID id) { return service.get(id); }
    @GetMapping("/search")
    public java.util.List<FlightResponse> search(
            @RequestParam(required=false) String departureCity,
            @RequestParam(required=false) String destination,
            @RequestParam(required=false) LocalDate date,
            @RequestParam(required=false) BigDecimal minPrice,
            @RequestParam(required=false) BigDecimal maxPrice,
            @RequestParam(required=false) String airline) {
        return service.search(departureCity, destination, date, minPrice, maxPrice, airline);
    }
    @PutMapping("/{id}")
    public FlightResponse update(@PathVariable UUID id, @Valid @RequestBody FlightRequest request) {
        return service.update(id, request);
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id); return ResponseEntity.noContent().build();
    }
    @PostMapping("/reservations")
    public ResponseEntity<FlightReservation> reserve(@Valid @RequestBody FlightReservationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.reserve(request));
    }
    @GetMapping("/reservations/{id}")
    public FlightReservation reservation(@PathVariable UUID id) { return service.getReservation(id); }
    @PutMapping("/reservations/{id}/cancel")
    public FlightReservation cancel(@PathVariable UUID id) { return service.cancel(id); }
}

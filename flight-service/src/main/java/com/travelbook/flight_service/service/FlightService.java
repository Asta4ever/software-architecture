package com.travelbook.flight_service.service;

import com.travelbook.flight_service.dto.*;
import com.travelbook.flight_service.entity.*;
import com.travelbook.flight_service.enums.ReservationStatus;
import com.travelbook.flight_service.exception.ResourceNotFoundException;
import com.travelbook.flight_service.repository.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FlightService {
    private final FlightRepository flightRepository;
    private final FlightReservationRepository reservationRepository;

    public FlightService(FlightRepository flightRepository,
                         FlightReservationRepository reservationRepository) {
        this.flightRepository = flightRepository;
        this.reservationRepository = reservationRepository;
    }

    @Transactional
    public FlightResponse create(FlightRequest request) {
        Flight flight = new Flight();
        apply(flight, request);
        flight.setAvailableSeats(request.totalSeats());
        return toResponse(flightRepository.save(flight));
    }

    @Transactional
    public FlightResponse update(java.util.UUID id, FlightRequest request) {
        Flight flight = flightRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Flight not found"));
        long sold = reservationRepository.reservedSeats(flight.getId());
        if (request.totalSeats() < sold) throw new IllegalArgumentException("Cannot reduce seats below reserved seats");
        apply(flight, request);
        flight.setTotalSeats(request.totalSeats());
        flight.setAvailableSeats(Math.toIntExact(request.totalSeats() - sold));
        flight.setStatus(flight.getAvailableSeats() == 0
                ? com.travelbook.flight_service.enums.FlightStatus.FULL
                : com.travelbook.flight_service.enums.FlightStatus.AVAILABLE);
        return toResponse(flightRepository.save(flight));
    }

    @Transactional
    public void delete(java.util.UUID id) {
        if (!flightRepository.existsById(id)) throw new ResourceNotFoundException("Flight not found");
        flightRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public Page<FlightResponse> list(Pageable pageable) {
        return flightRepository.findAll(pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public FlightResponse get(java.util.UUID id) {
        return toResponse(flightRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Flight not found")));
    }

    @Transactional(readOnly = true)
    public List<FlightResponse> search(String departureCity, String destination, LocalDate date,
                                       java.math.BigDecimal minPrice, java.math.BigDecimal maxPrice,
                                       String airline) {
        if (departureCity != null && destination != null && date != null) {
            return flightRepository.findByDepartureCityIgnoreCaseAndArrivalCityIgnoreCaseAndDepartureAtGreaterThanEqualAndDepartureAtLessThan(
                            departureCity, destination, date.atStartOfDay(), date.plusDays(1).atStartOfDay()).stream()
                    .filter(f -> minPrice == null || f.getPrice().compareTo(minPrice) >= 0)
                    .filter(f -> maxPrice == null || f.getPrice().compareTo(maxPrice) <= 0)
                    .filter(f -> airline == null || f.getAirline().equalsIgnoreCase(airline))
                    .map(this::toResponse).toList();
        }
        return flightRepository.findAll().stream()
                .filter(f -> departureCity == null || f.getDepartureCity().equalsIgnoreCase(departureCity))
                .filter(f -> destination == null || f.getDestination().equalsIgnoreCase(destination))
                .filter(f -> date == null || f.getDepartureDate().equals(date))
                .filter(f -> minPrice == null || f.getPrice().compareTo(minPrice) >= 0)
                .filter(f -> maxPrice == null || f.getPrice().compareTo(maxPrice) <= 0)
                .filter(f -> airline == null || f.getAirline().equalsIgnoreCase(airline))
                .map(this::toResponse).toList();
    }

    @Transactional
    public FlightReservation reserve(FlightReservationRequest request) {
        List<FlightReservation> existing = reservationRepository.findByBookingId(request.bookingId());
        if (!existing.isEmpty()) return existing.get(0);
        Flight flight = flightRepository.findForUpdate(request.flightId())
                .orElseThrow(() -> new ResourceNotFoundException("Flight not found"));
        if (flight.getAvailableSeats() < request.seats()) throw new IllegalArgumentException("Not enough seats available");
        flight.setAvailableSeats(flight.getAvailableSeats() - request.seats());
        if (flight.getAvailableSeats() == 0) flight.setStatus(com.travelbook.flight_service.enums.FlightStatus.FULL);
        FlightReservation reservation = new FlightReservation();
        reservation.setBookingId(request.bookingId());
        reservation.setUserId(request.userId());
        reservation.setFlight(flight);
        reservation.setPassengerName(request.passengerName());
        reservation.setPassengerEmail(request.passengerEmail());
        reservation.setSeats(request.seats());
        reservation.setReservedPrice(flight.getPrice().multiply(java.math.BigDecimal.valueOf(request.seats())));
        reservation.setCurrency(flight.getCurrency());
        reservation.setStatus(ReservationStatus.RESERVED);
        return reservationRepository.save(reservation);
    }

    @Transactional
    public FlightReservation cancel(java.util.UUID id) {
        FlightReservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Flight reservation not found"));
        if (reservation.getStatus() != ReservationStatus.CANCELLED) {
            Flight flight = reservation.getFlight();
            flight.setAvailableSeats(flight.getAvailableSeats() + reservation.getSeats());
            flight.setStatus(com.travelbook.flight_service.enums.FlightStatus.AVAILABLE);
            reservation.setStatus(ReservationStatus.CANCELLED);
        }
        return reservationRepository.save(reservation);
    }

    @Transactional(readOnly = true)
    public FlightReservation getReservation(java.util.UUID id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Flight reservation not found"));
    }

    private void apply(Flight flight, FlightRequest request) {
        flight.setAirline(request.airline());
        flight.setFlightNumber(request.flightNumber());
        flight.setDepartureCity(request.departureCity());
        flight.setDestination(request.destination());
        flight.setDepartureAt(LocalDateTime.of(request.departureDate(), request.departureTime()));
        flight.setArrivalAt(LocalDateTime.of(request.arrivalDate(), request.arrivalTime()));
        flight.setTotalSeats(request.totalSeats());
        flight.setPrice(request.price());
        flight.setCurrency(request.currency().toUpperCase(java.util.Locale.ROOT));
        flight.setStatus(com.travelbook.flight_service.enums.FlightStatus.AVAILABLE);
    }

    private FlightResponse toResponse(Flight flight) {
        return new FlightResponse(flight.getId(), flight.getAirline(), flight.getFlightNumber(),
                flight.getDepartureCity(), flight.getDestination(), flight.getDepartureDate(),
                flight.getDepartureTime(), flight.getAvailableSeats(), flight.getTotalSeats(), flight.getPrice());
    }
}

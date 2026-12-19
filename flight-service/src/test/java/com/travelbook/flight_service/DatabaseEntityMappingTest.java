package com.travelbook.flight_service;

import static org.junit.jupiter.api.Assertions.*;

import com.travelbook.flight_service.entity.Flight;
import com.travelbook.flight_service.entity.FlightProvider;
import com.travelbook.flight_service.entity.FlightReservation;
import com.travelbook.flight_service.enums.FlightStatus;
import com.travelbook.flight_service.enums.ReservationStatus;
import com.travelbook.flight_service.repository.FlightProviderRepository;
import com.travelbook.flight_service.repository.FlightRepository;
import com.travelbook.flight_service.repository.FlightReservationRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
class DatabaseEntityMappingTest {
    @Autowired private FlightRepository flights;
    @Autowired private FlightProviderRepository providers;
    @Autowired private FlightReservationRepository reservations;

    @Test
    @Transactional
    void persistsFlightProviderFlightAndReservation() {
        FlightProvider provider = new FlightProvider();
        provider.setName("Mapping Test Provider");
        provider = providers.saveAndFlush(provider);

        Flight flight = new Flight();
        flight.setProvider(provider);
        flight.setFlightNumber("TB-" + UUID.randomUUID().toString().substring(0, 8));
        flight.setAirline("Test Air");
        flight.setDepartureCity("Paris");
        flight.setArrivalCity("Rome");
        flight.setDepartureAt(LocalDateTime.now().plusDays(2));
        flight.setArrivalAt(LocalDateTime.now().plusDays(2).plusHours(2));
        flight.setPrice(new BigDecimal("99.50"));
        flight.setCurrency("EUR");
        flight.setAvailableSeats(5);
        flight.setStatus(FlightStatus.AVAILABLE);
        flight = flights.saveAndFlush(flight);

        FlightReservation reservation = new FlightReservation();
        reservation.setBookingId(UUID.randomUUID());
        reservation.setFlight(flight);
        reservation.setPassengerName("Test Passenger");
        reservation.setSeats(1);
        reservation.setReservedPrice(flight.getPrice());
        reservation.setCurrency(flight.getCurrency());
        reservation.setStatus(ReservationStatus.PENDING);
        reservation = reservations.saveAndFlush(reservation);
        assertEquals(flight.getId(), reservations.findById(reservation.getId()).orElseThrow().getFlight().getId());
        assertEquals(1, reservations.reservedSeats(flight.getId()));

        reservations.delete(reservation);
        flights.delete(flight);
        providers.delete(provider);
        providers.flush();
    }
}

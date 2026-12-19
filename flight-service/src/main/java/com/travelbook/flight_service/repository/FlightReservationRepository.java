package com.travelbook.flight_service.repository;

import com.travelbook.flight_service.entity.FlightReservation;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FlightReservationRepository extends JpaRepository<FlightReservation, UUID> {
    List<FlightReservation> findByBookingId(UUID bookingId);

    @Query("select coalesce(sum(r.seats), 0) from FlightReservation r where r.flight.id = :flightId and r.status <> com.travelbook.flight_service.enums.ReservationStatus.CANCELLED")
    long reservedSeats(@Param("flightId") UUID flightId);
}

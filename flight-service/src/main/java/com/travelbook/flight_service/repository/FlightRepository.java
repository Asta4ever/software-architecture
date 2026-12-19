package com.travelbook.flight_service.repository;

import com.travelbook.flight_service.entity.Flight;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface FlightRepository extends JpaRepository<Flight, UUID>, JpaSpecificationExecutor<Flight> {
    List<Flight> findByDepartureCityIgnoreCaseAndArrivalCityIgnoreCaseAndDepartureAtGreaterThanEqualAndDepartureAtLessThan(
            String departureCity, String arrivalCity, LocalDateTime start, LocalDateTime end);
}

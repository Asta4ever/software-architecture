package com.travelbook.flight_service.repository;

import com.travelbook.flight_service.entity.FlightProvider;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FlightProviderRepository extends JpaRepository<FlightProvider, UUID> {}

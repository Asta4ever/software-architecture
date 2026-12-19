package com.travelbook.hotel_service.repository;
import com.travelbook.hotel_service.entity.HotelProvider;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface HotelProviderRepository extends JpaRepository<HotelProvider, UUID> {}

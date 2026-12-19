package com.travelbook.hotel_service.repository;
import com.travelbook.hotel_service.entity.Hotel;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface HotelRepository extends JpaRepository<Hotel, UUID> {
    List<Hotel> findByCityIgnoreCaseAndCountryIgnoreCaseAndStars(String city, String country, Integer stars);
}

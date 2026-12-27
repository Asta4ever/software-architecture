package com.travelbook.booking_service.repository;
import com.travelbook.booking_service.entity.Booking;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface BookingRepository extends JpaRepository<Booking,UUID>{
 List<Booking> findByUserId(UUID userId);
 List<Booking> findByStatusAndCreatedAtBefore(com.travelbook.booking_service.enums.BookingStatus status,java.time.Instant limit);
}

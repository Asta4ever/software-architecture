package com.travelbook.booking_service.repository;
import com.travelbook.booking_service.entity.BookingEvent;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface BookingEventRepository extends JpaRepository<BookingEvent,UUID>{
 @Query(value = "select count(*) from booking_events where JSON_UNQUOTE(JSON_EXTRACT(event_data, '$.eventId')) = :eventId", nativeQuery = true)
 long countByEventId(@Param("eventId") String eventId);
 List<BookingEvent> findByBookingIdOrderByCreatedAtAsc(UUID bookingId);
}

package com.travelbook.booking_service.repository;
import com.travelbook.booking_service.entity.BookingItem;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface BookingItemRepository extends JpaRepository<BookingItem,UUID>{}

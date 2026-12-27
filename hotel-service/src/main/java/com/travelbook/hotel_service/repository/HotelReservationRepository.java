package com.travelbook.hotel_service.repository;
import com.travelbook.hotel_service.entity.HotelReservation;
import com.travelbook.hotel_service.enums.HotelReservationStatus;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface HotelReservationRepository extends JpaRepository<HotelReservation, UUID> {
 java.util.List<HotelReservation> findByBookingId(UUID bookingId);
    @Query("select coalesce(sum(r.rooms),0) from HotelReservation r where r.room.id=:roomId and r.status<>com.travelbook.hotel_service.enums.HotelReservationStatus.CANCELLED and r.checkIn<:checkOut and r.checkOut>:checkIn")
    int reservedRooms(@Param("roomId") UUID roomId, @Param("checkIn") LocalDate checkIn, @Param("checkOut") LocalDate checkOut);
}

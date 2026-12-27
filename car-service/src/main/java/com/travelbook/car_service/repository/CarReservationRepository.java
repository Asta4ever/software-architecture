package com.travelbook.car_service.repository;
import com.travelbook.car_service.entity.*; import com.travelbook.car_service.enums.CarReservationStatus;
import java.time.LocalDateTime; import java.util.UUID;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface CarReservationRepository extends JpaRepository<CarReservation,UUID>{
 java.util.List<CarReservation> findByBookingId(UUID bookingId);
 @Query("select count(r)>0 from CarReservation r where r.car.id=:carId and r.status<>:cancelled and r.pickupDate<:returnDate and r.returnDate>:pickupDate")
 boolean overlaps(@Param("carId")UUID carId,@Param("pickupDate")LocalDateTime pickupDate,@Param("returnDate")LocalDateTime returnDate,@Param("cancelled")CarReservationStatus cancelled);
}

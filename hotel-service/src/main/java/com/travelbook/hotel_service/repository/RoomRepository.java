package com.travelbook.hotel_service.repository;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.travelbook.hotel_service.entity.Room;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface RoomRepository extends JpaRepository<Room, UUID> { List<Room> findByHotelId(UUID hotelId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Room e where e.id = :id")
    Optional<Room> findForUpdate(@Param("id") UUID id);
}

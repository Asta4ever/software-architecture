package com.travelbook.car_service.repository;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.travelbook.car_service.entity.Car; import java.util.UUID; import org.springframework.data.jpa.repository.JpaRepository;
public interface CarRepository extends JpaRepository<Car,UUID>{

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Car e where e.id = :id")
    Optional<Car> findForUpdate(@Param("id") UUID id);
}

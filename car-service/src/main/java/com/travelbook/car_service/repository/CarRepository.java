package com.travelbook.car_service.repository;
import com.travelbook.car_service.entity.Car; import java.util.UUID; import org.springframework.data.jpa.repository.JpaRepository;
public interface CarRepository extends JpaRepository<Car,UUID>{}

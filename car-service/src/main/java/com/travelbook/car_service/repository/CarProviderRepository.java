package com.travelbook.car_service.repository;
import com.travelbook.car_service.entity.CarProvider; import java.util.UUID; import org.springframework.data.jpa.repository.JpaRepository;
public interface CarProviderRepository extends JpaRepository<CarProvider,UUID>{}

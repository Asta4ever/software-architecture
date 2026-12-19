package com.travelbook.car_service;

import static org.junit.jupiter.api.Assertions.*;

import com.travelbook.car_service.entity.Car;
import com.travelbook.car_service.entity.CarProvider;
import com.travelbook.car_service.entity.CarReservation;
import com.travelbook.car_service.enums.CarReservationStatus;
import com.travelbook.car_service.repository.CarProviderRepository;
import com.travelbook.car_service.repository.CarRepository;
import com.travelbook.car_service.repository.CarReservationRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
class DatabaseEntityMappingTest {
    @Autowired private CarRepository cars;
    @Autowired private CarProviderRepository providers;
    @Autowired private CarReservationRepository reservations;

    @Test
    @Transactional
    void persistsCarProviderCarAndReservation() {
        CarProvider provider = new CarProvider();
        provider.setName("Mapping Test Provider");
        provider = providers.saveAndFlush(provider);

        Car car = new Car();
        car.setProvider(provider);
        car.setBrand("Test");
        car.setModel("Model");
        car.setPickupCity("Paris");
        car.setPricePerDay(new BigDecimal("12.50"));
        car.setCurrency("EUR");
        car.setAvailable(true);
        car = cars.saveAndFlush(car);

        CarReservation reservation = new CarReservation();
        reservation.setBookingId(UUID.randomUUID());
        reservation.setCar(car);
        reservation.setPickupDate(LocalDateTime.now().plusDays(1));
        reservation.setReturnDate(LocalDateTime.now().plusDays(2));
        reservation.setTotalPrice(new BigDecimal("12.50"));
        reservation.setCurrency(car.getCurrency());
        reservation.setStatus(CarReservationStatus.PENDING);
        reservation = reservations.saveAndFlush(reservation);
        assertEquals(car.getId(), reservations.findById(reservation.getId()).orElseThrow().getCar().getId());

        reservation.setStatus(CarReservationStatus.RESERVED);
        reservations.saveAndFlush(reservation);
        reservations.delete(reservation);
        cars.delete(car);
        providers.delete(provider);
        providers.flush();
    }
}

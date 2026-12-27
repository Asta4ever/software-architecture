package com.travelbook.car_service.service;
import com.travelbook.car_service.dto.Dtos.*;
import com.travelbook.car_service.entity.*;
import com.travelbook.car_service.enums.CarReservationStatus;
import com.travelbook.car_service.exception.Exceptions.ResourceNotFoundException;
import com.travelbook.car_service.repository.*;
import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CarService {
 private final CarRepository carRepository;
 private final CarReservationRepository reservationRepository;
 public CarService(CarRepository carRepository,CarReservationRepository reservationRepository){this.carRepository=carRepository;this.reservationRepository=reservationRepository;}
 @Transactional public CarResponse create(CarRequest r){Car c=new Car();apply(c,r);c.setAvailable(true);return toResponse(carRepository.save(c));}
 @Transactional public CarResponse update(UUID id,CarRequest r){Car c=carRepository.findById(id).orElseThrow(()->new ResourceNotFoundException("Car not found"));apply(c,r);return toResponse(carRepository.save(c));}
 @Transactional public void delete(UUID id){if(!carRepository.existsById(id))throw new ResourceNotFoundException("Car not found");carRepository.deleteById(id);}
 @Transactional(readOnly=true) public Page<CarResponse> list(Pageable p){return carRepository.findAll(p).map(this::toResponse);}
 @Transactional(readOnly=true) public CarResponse get(UUID id){return toResponse(carRepository.findById(id).orElseThrow(()->new ResourceNotFoundException("Car not found")));}
 @Transactional(readOnly=true) public List<CarResponse> search(String city,String category,String brand,String model){
  return carRepository.findAll().stream()
   .filter(c->c.isAvailable())
   .filter(c->city==null||c.getCity().equalsIgnoreCase(city))
   .filter(c->category==null||c.getCategory().equalsIgnoreCase(category))
   .filter(c->brand==null||c.getBrand().equalsIgnoreCase(brand))
   .filter(c->model==null||c.getModel().equalsIgnoreCase(model)).map(this::toResponse).toList();
 }
 @Transactional public CarReservation reserve(CarReservationRequest r){
  if(!r.returnDate().isAfter(r.pickupDate()))throw new IllegalArgumentException("returnDate must be after pickupDate");
  Car c=carRepository.findForUpdate(r.carId()).orElseThrow(()->new ResourceNotFoundException("Car not found"));
  if(!c.isAvailable())throw new IllegalArgumentException("Car is not available");
  if(reservationRepository.overlaps(c.getId(),r.pickupDate().atStartOfDay(),r.returnDate().atStartOfDay(),CarReservationStatus.CANCELLED))throw new IllegalArgumentException("Car is already reserved for these dates");
  long days=ChronoUnit.DAYS.between(r.pickupDate(),r.returnDate());
  BigDecimal total=c.getPricePerDay().multiply(BigDecimal.valueOf(days));
  CarReservation reservation=new CarReservation();
  reservation.setBookingId(r.bookingId());reservation.setUserId(r.userId());reservation.setCar(c);
  reservation.setPickupDate(r.pickupDate().atStartOfDay());reservation.setReturnDate(r.returnDate().atStartOfDay());
  reservation.setPickupLocation(r.pickupLocation()!=null?r.pickupLocation():c.getPickupLocation());
  reservation.setReturnLocation(r.returnLocation()!=null?r.returnLocation():c.getReturnLocation());
  reservation.setTotalPrice(total);reservation.setCurrency(c.getCurrency());reservation.setStatus(CarReservationStatus.RESERVED);
  return reservationRepository.save(reservation);
 }
 @Transactional public CarReservation cancel(UUID id){CarReservation r=reservationRepository.findById(id).orElseThrow(()->new ResourceNotFoundException("Car reservation not found"));r.setStatus(CarReservationStatus.CANCELLED);return reservationRepository.save(r);}
 @Transactional(readOnly=true) public CarReservation getReservation(UUID id){return reservationRepository.findById(id).orElseThrow(()->new ResourceNotFoundException("Car reservation not found"));}
 private void apply(Car c,CarRequest r){c.setBrand(r.brand());c.setModel(r.model());c.setCategory(r.category());c.setCity(r.city());c.setPickupLocation(r.pickupLocation());c.setReturnLocation(r.returnLocation());c.setPricePerDay(r.pricePerDay());c.setCurrency(r.currency()==null?"EUR":r.currency().toUpperCase(Locale.ROOT));}
 private CarResponse toResponse(Car c){return new CarResponse(c.getId(),c.getBrand(),c.getModel(),c.getCategory(),c.getCity(),c.getPickupLocation(),c.getReturnLocation(),c.getPricePerDay(),c.isAvailable());}
}

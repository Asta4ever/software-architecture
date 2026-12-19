package com.travelbook.car_service.controller;
import com.travelbook.car_service.dto.Dtos.*;
import com.travelbook.car_service.entity.CarReservation;
import com.travelbook.car_service.service.CarService;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/cars")
public class CarController {
 private final CarService service;
 public CarController(CarService service){this.service=service;}
 @PostMapping public ResponseEntity<CarResponse> create(@Valid @RequestBody CarRequest r){return ResponseEntity.status(HttpStatus.CREATED).body(service.create(r));}
 @GetMapping public Page<CarResponse> list(Pageable p){return service.list(p);}
 @GetMapping("/{id}") public CarResponse get(@PathVariable UUID id){return service.get(id);}
 @GetMapping("/search") public List<CarResponse> search(@RequestParam(required=false)String city,@RequestParam(required=false)String category,@RequestParam(required=false)String brand,@RequestParam(required=false)String model){return service.search(city,category,brand,model);}
 @PutMapping("/{id}") public CarResponse update(@PathVariable UUID id,@Valid @RequestBody CarRequest r){return service.update(id,r);}
 @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable UUID id){service.delete(id);return ResponseEntity.noContent().build();}
 @PostMapping("/reservations") public ResponseEntity<CarReservation> reserve(@Valid @RequestBody CarReservationRequest r){return ResponseEntity.status(HttpStatus.CREATED).body(service.reserve(r));}
 @GetMapping("/reservations/{id}") public CarReservation reservation(@PathVariable UUID id){return service.getReservation(id);}
 @PutMapping("/reservations/{id}/cancel") public CarReservation cancel(@PathVariable UUID id){return service.cancel(id);}
}

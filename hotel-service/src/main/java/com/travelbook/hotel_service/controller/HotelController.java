package com.travelbook.hotel_service.controller;
import com.travelbook.hotel_service.dto.*;
import com.travelbook.hotel_service.entity.HotelReservation;
import com.travelbook.hotel_service.service.HotelService;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/hotels")
public class HotelController {
    private final HotelService service;
    public HotelController(HotelService service){this.service=service;}
    @PostMapping public ResponseEntity<HotelResponse> create(@Valid @RequestBody HotelRequest r){return ResponseEntity.status(HttpStatus.CREATED).body(service.create(r));}
    @GetMapping public Page<HotelResponse> list(Pageable p){return service.list(p);}
    @GetMapping("/{id}") public HotelResponse get(@PathVariable UUID id){return service.get(id);}
    @GetMapping("/search") public List<HotelResponse> search(@RequestParam(required=false) String city,@RequestParam(required=false) String country,@RequestParam(required=false) Integer stars){return service.search(city,country,stars);}
    @PutMapping("/{id}") public HotelResponse update(@PathVariable UUID id,@Valid @RequestBody HotelRequest r){return service.update(id,r);}
    @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable UUID id){service.delete(id);return ResponseEntity.noContent().build();}
    @GetMapping("/{id}/rooms") public List<RoomResponse> rooms(@PathVariable UUID id){return service.rooms(id);}
    @PostMapping("/reservations") public ResponseEntity<HotelReservation> reserve(@Valid @RequestBody HotelReservationRequest r){return ResponseEntity.status(HttpStatus.CREATED).body(service.reserve(r));}
    @GetMapping("/reservations/{id}") public HotelReservation reservation(@PathVariable UUID id){return service.getReservation(id);}
    @PutMapping("/reservations/{id}/cancel") public HotelReservation cancel(@PathVariable UUID id){return service.cancel(id);}
}

package com.travelbook.booking_service.controller;
import com.travelbook.booking_service.dto.BookingDtos.*;
import com.travelbook.booking_service.entity.BookingEvent;
import com.travelbook.booking_service.service.BookingService;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/bookings")
public class BookingController {
 private final BookingService service;
 public BookingController(BookingService service){this.service=service;}
 @PostMapping public ResponseEntity<BookingResponse> create(@Valid @RequestBody CreateBookingRequest r){return ResponseEntity.status(HttpStatus.CREATED).body(service.create(r));}
 @GetMapping public Page<BookingResponse> list(Pageable p){return service.list(p);}
 @GetMapping("/{id}") public BookingResponse get(@PathVariable UUID id){return service.get(id);}
 @GetMapping("/user/{userId}") public List<BookingResponse> byUser(@PathVariable UUID userId){return service.byUser(userId);}
 @PutMapping("/{id}/cancel") public BookingResponse cancel(@PathVariable UUID id){return service.cancel(id);}
 @GetMapping("/{id}/events") public List<BookingEvent> events(@PathVariable UUID id){return service.events(id);}
}

package com.travelbook.booking_service.service;

import com.travelbook.booking_service.dto.BookingDtos.*;
import com.travelbook.booking_service.entity.*;
import com.travelbook.booking_service.enums.*;
import com.travelbook.booking_service.messaging.*;
import com.travelbook.booking_service.repository.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {
 private final BookingRepository bookings;
 private final BookingItemRepository items;
 private final BookingEventRepository events;
 private final RabbitTemplate rabbit;
 public BookingService(BookingRepository bookings,BookingItemRepository items,BookingEventRepository events,RabbitTemplate rabbit){
  this.bookings=bookings;this.items=items;this.events=events;this.rabbit=rabbit;
 }
 @Transactional
 public BookingResponse create(CreateBookingRequest r){
  Booking b=new Booking();b.setUserId(r.userId());b.setBookingReference("TB-"+UUID.randomUUID());b.setCurrency(r.currency()==null?"EUR":r.currency().toUpperCase(Locale.ROOT));b.setStatus(BookingStatus.PENDING);b.setTotalAmount(BigDecimal.ZERO);
  b=bookings.save(b);
  BigDecimal total=BigDecimal.ZERO;
  for(BookingItemRequest ir:r.items()){
   BookingItem i=new BookingItem();i.setBooking(b);i.setType(ir.type());i.setReferenceId(ir.referenceId());
   i.setQuantity(ir.quantity()==null?1:ir.quantity());i.setUnitPrice(ir.unitPrice());i.setPrice(ir.unitPrice().multiply(BigDecimal.valueOf(i.getQuantity())));i.setCurrency(b.getCurrency());i.setStatus(BookingItemStatus.PENDING);
   i=items.save(i);b.getItems().add(i);
   if(ir.unitPrice()!=null)total=total.add(ir.unitPrice().multiply(BigDecimal.valueOf(i.getQuantity())));
  }
  b.setTotalAmount(total);b.setStatus(BookingStatus.PENDING);b.setUpdatedAt(Instant.now());b=bookings.save(b);
  recordEvent(b,"TripRequested",Map.of("userId",b.getUserId(),"items",r.items()));
  publish("trip.requested",b,"TripRequested",Map.of("userId",b.getUserId()));
  for(BookingItem item:b.getItems()){
   if(item.getType()==BookingItemType.FLIGHT) publish("flight.reservation.requested",b,"FlightReservationRequested",Map.of("flightId",item.getReferenceId(),"quantity",item.getQuantity()));
   if(item.getType()==BookingItemType.HOTEL) publish("hotel.reservation.requested",b,"HotelReservationRequested",Map.of("roomId",item.getReferenceId(),"quantity",item.getQuantity()));
   if(item.getType()==BookingItemType.CAR) publish("car.reservation.requested",b,"CarReservationRequested",Map.of("carId",item.getReferenceId(),"quantity",item.getQuantity()));
  }
  return toResponse(b);
 }
 @Transactional(readOnly=true) public Page<BookingResponse> list(Pageable p){return bookings.findAll(p).map(this::toResponse);}
 @Transactional(readOnly=true) public BookingResponse get(UUID id){return toResponse(bookings.findById(id).orElseThrow(()->new IllegalArgumentException("Booking not found")));}
 @Transactional(readOnly=true) public List<BookingResponse> byUser(UUID userId){return bookings.findByUserId(userId).stream().map(this::toResponse).toList();}
 @Transactional public BookingResponse cancel(UUID id){
  Booking b=bookings.findById(id).orElseThrow(()->new IllegalArgumentException("Booking not found"));
  b.setStatus(BookingStatus.CANCELLED);b.setUpdatedAt(Instant.now());
  for(BookingItem i:b.getItems())if(i.getStatus()!=BookingItemStatus.CANCELLED){
   i.setStatus(BookingItemStatus.CANCELLED);
   if(i.getProviderReservationId()!=null){
    if(i.getType()==BookingItemType.FLIGHT)publish("flight.cancellation.requested",b,"FlightCancellationRequested",Map.of("reservationId",i.getProviderReservationId()));
    if(i.getType()==BookingItemType.HOTEL)publish("hotel.cancellation.requested",b,"HotelCancellationRequested",Map.of("reservationId",i.getProviderReservationId()));
    if(i.getType()==BookingItemType.CAR)publish("car.cancellation.requested",b,"CarCancellationRequested",Map.of("reservationId",i.getProviderReservationId()));
   }
  }
  recordEvent(b,"TripCancelled",Map.of("reason","Cancelled by user"));
  publish("trip.cancelled",b,"TripCancelled",Map.of("reason","Cancelled by user"));
  return toResponse(bookings.save(b));
 }
 @Transactional(readOnly=true) public List<BookingEvent> events(UUID id){
  if(!bookings.existsById(id))throw new IllegalArgumentException("Booking not found");
  return events.findByBookingIdOrderByCreatedAtAsc(id);
 }
 @Transactional
 public void confirmPayment(UUID bookingId){
  Booking b=bookings.findById(bookingId).orElseThrow(()->new IllegalArgumentException("Booking not found"));
  b.setStatus(BookingStatus.CONFIRMED);b.setUpdatedAt(Instant.now());bookings.save(b);
  recordEvent(b,"TripConfirmed",Map.of());
  publish("trip.confirmed",b,"TripConfirmed",Map.of());
 }
 @Transactional
 public void failService(UUID bookingId,String eventType,UUID reservationId){
  Booking b=bookings.findById(bookingId).orElseThrow(()->new IllegalArgumentException("Booking not found"));
  b.setStatus(BookingStatus.FAILED);b.setUpdatedAt(Instant.now());recordEvent(b,eventType,Map.of("reservationId",reservationId));bookings.save(b);
  cancel(bookingId);
 }
 private void recordEvent(Booking b,String type,Object payload){
  BookingEvent e=new BookingEvent();e.setBooking(b);e.setEventType(type);e.setEventId(UUID.randomUUID());
  e.setEventData(Map.of("eventId",e.getEventId().toString(),"payload",payload));events.save(e);
 }
 private void publish(String routingKey,Booking b,String type,Object payload){
  EventEnvelope envelope=new EventEnvelope(UUID.randomUUID(),b.getId(),type,payload);
  rabbit.convertAndSend(RabbitConfig.EXCHANGE,routingKey,envelope);
 }
 private BookingResponse toResponse(Booking b){
  List<BookingItemResponse> ri=b.getItems().stream().map(i->new BookingItemResponse(i.getId(),i.getType(),i.getReferenceId(),i.getQuantity(),i.getUnitPrice(),i.getStatus().name(),i.getProviderReservationId())).toList();
  return new BookingResponse(b.getId(),b.getUserId(),b.getStatus().name(),b.getTotalAmount(),b.getCurrency(),ri);
 }
}

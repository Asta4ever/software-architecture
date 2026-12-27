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
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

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
  FlightSelection f=r.flight(); HotelSelection h=r.hotel(); CarSelection c=r.car();
  addItem(b,BookingItemType.FLIGHT,f.flightId(),f.expectedPrice());
  addItem(b,BookingItemType.HOTEL,h.roomId(),h.expectedPrice());
  addItem(b,BookingItemType.CAR,c.carId(),c.expectedPrice());

  Map<String,Object> flight=new HashMap<>();
  flight.put("flightId",f.flightId().toString());flight.put("seats",f.seats());
  flight.put("passengerName",f.passengerName());flight.put("passengerEmail",f.passengerEmail());
  Map<String,Object> hotel=new HashMap<>();
  hotel.put("roomId",h.roomId().toString());hotel.put("checkIn",h.checkIn().toString());hotel.put("checkOut",h.checkOut().toString());
  hotel.put("rooms",h.rooms());hotel.put("guests",h.guests());
  Map<String,Object> car=new HashMap<>();
  car.put("carId",c.carId().toString());car.put("pickupDate",c.pickupDate().toString());car.put("returnDate",c.returnDate().toString());
  car.put("pickupLocation",c.pickupLocation());car.put("returnLocation",c.returnLocation());
  for(Map<String,Object> payload:List.of(flight,hotel,car))payload.put("userId",r.userId().toString());

  recordEvent(b,"TripRequested",Map.of("userId",r.userId().toString(),"flight",flight,"hotel",hotel,"car",car));
  publish("trip.requested",b,"TripRequested",Map.of("userId",r.userId().toString()));
  publish("flight.reservation.requested",b,"FlightReservationRequested",flight);
  publish("hotel.reservation.requested",b,"HotelReservationRequested",hotel);
  publish("car.reservation.requested",b,"CarReservationRequested",car);
  return toResponse(b);
 }
 // The stored price is the expected one until the supplier confirms its own.
 private void addItem(Booking b,BookingItemType type,UUID referenceId,BigDecimal expectedPrice){
  BookingItem i=new BookingItem();i.setBooking(b);i.setType(type);i.setReferenceId(referenceId);
  i.setPrice(expectedPrice);i.setCurrency(b.getCurrency());i.setStatus(BookingItemStatus.PENDING);
  b.getItems().add(items.save(i));
 }
 @Transactional(readOnly=true) public Page<BookingResponse> list(Pageable p){return bookings.findAll(p).map(this::toResponse);}
 @Transactional(readOnly=true) public BookingResponse get(UUID id){return toResponse(bookings.findById(id).orElseThrow(()->new IllegalArgumentException("Booking not found")));}
 @Transactional(readOnly=true) public List<BookingResponse> byUser(UUID userId){return bookings.findByUserId(userId).stream().map(this::toResponse).toList();}
 @Transactional public BookingResponse cancel(UUID id){
  Booking b=bookings.findById(id).orElseThrow(()->new IllegalArgumentException("Booking not found"));
  // A paid trip has to be refunded as well.
  if(b.getStatus()==BookingStatus.CONFIRMED)requestRefund(b);
  b.setStatus(BookingStatus.CANCELLED);b.setUpdatedAt(Instant.now());
  release(b);
  recordEvent(b,"TripCancelled",Map.of("reason","Cancelled by user"));
  publish("trip.cancelled",b,"TripCancelled",Map.of("reason","Cancelled by user"));
  return toResponse(bookings.save(b));
 }
 @Transactional(readOnly=true) public List<BookingEvent> events(UUID id){
  if(!bookings.existsById(id))throw new IllegalArgumentException("Booking not found");
  return events.findByBookingIdOrderByCreatedAtAsc(id);
 }
 @Transactional
 public void confirmReservation(UUID bookingId,BookingItemType type,UUID reservationId,BigDecimal price,String currency){
  Booking b=bookings.findById(bookingId).orElseThrow(()->new IllegalArgumentException("Booking not found"));
  BookingItem item=b.getItems().stream().filter(i->i.getType()==type).findFirst()
   .orElseThrow(()->new IllegalArgumentException("Booking has no "+type+" item"));
  if(b.getStatus()==BookingStatus.FAILED||b.getStatus()==BookingStatus.CANCELLED){
   // The supplier answered after the trip was given up: release what it just reserved.
   item.setProviderReservationId(reservationId);item.setStatus(BookingItemStatus.CANCELLED);
   requestCancellation(b,type,reservationId);
   return;
  }
  // A late or repeated reply must not touch a trip that is being paid or is confirmed.
  if(b.getStatus()!=BookingStatus.PENDING)return;
  item.setProviderReservationId(reservationId);
  if(!b.getCurrency().equals(currency)){
   failService(bookingId,type+" currency "+currency+" differs from trip currency "+b.getCurrency()+" (conversion not supported yet)",reservationId);
   return;
  }
  if(price.compareTo(item.getPrice())>0){
   failService(bookingId,type+" price rose from "+item.getPrice()+" to "+price+" "+currency,reservationId);
   return;
  }
  item.setPrice(price);item.setStatus(BookingItemStatus.RESERVED);
  if(b.getItems().stream().allMatch(i->i.getStatus()==BookingItemStatus.RESERVED)){
   b.setTotalAmount(b.getItems().stream().map(BookingItem::getPrice).reduce(BigDecimal.ZERO,BigDecimal::add));
   b.setStatus(BookingStatus.PAYMENT_PENDING);b.setUpdatedAt(Instant.now());
   publish("payment.requested",b,"PaymentRequested",Map.of("amount",b.getTotalAmount().toPlainString(),"currency",b.getCurrency()));
  }
 }
 @Transactional
 public void confirmPayment(UUID bookingId){
  Booking b=bookings.findById(bookingId).orElseThrow(()->new IllegalArgumentException("Booking not found"));
  if(b.getStatus()==BookingStatus.FAILED||b.getStatus()==BookingStatus.CANCELLED){requestRefund(b);return;}
  if(b.getStatus()!=BookingStatus.PAYMENT_PENDING)return;
  b.setStatus(BookingStatus.CONFIRMED);b.setUpdatedAt(Instant.now());bookings.save(b);
  recordEvent(b,"TripConfirmed",Map.of());
  publish("trip.confirmed",b,"TripConfirmed",Map.of());
 }
 @Transactional
 public void failService(UUID bookingId,String reason,UUID reservationId){
  Booking b=bookings.findById(bookingId).orElseThrow(()->new IllegalArgumentException("Booking not found"));
  if(b.getStatus()!=BookingStatus.PENDING&&b.getStatus()!=BookingStatus.PAYMENT_PENDING)return;
  b.setStatus(BookingStatus.FAILED);b.setFailureReason(reason);b.setUpdatedAt(Instant.now());recordEvent(b,"TripFailed",Map.of("reason",reason,"reservationId",reservationId));
  release(b);
  publish("trip.failed",b,"TripFailed",Map.of("reason",reason));
  bookings.save(b);
 }
 // Compensation: give back every reservation the trip holds.
 private void release(Booking b){
  for(BookingItem i:b.getItems())if(i.getStatus()!=BookingItemStatus.CANCELLED){
   i.setStatus(BookingItemStatus.CANCELLED);
   if(i.getProviderReservationId()!=null)requestCancellation(b,i.getType(),i.getProviderReservationId());
  }
 }
 private void requestCancellation(Booking b,BookingItemType type,UUID reservationId){
  String supplier=type.name().toLowerCase(Locale.ROOT);
  String event=supplier.substring(0,1).toUpperCase(Locale.ROOT)+supplier.substring(1)+"CancellationRequested";
  publish(supplier+".cancellation.requested",b,event,Map.of("reservationId",reservationId.toString()));
 }
 private void requestRefund(Booking b){
  publish("payment.refund.requested",b,"PaymentRefundRequested",Map.of("reason","Trip cancelled"));
 }
 private void recordEvent(Booking b,String type,Object payload){
  BookingEvent e=new BookingEvent();e.setBooking(b);e.setEventType(type);e.setEventId(UUID.randomUUID());
  e.setEventData(Map.of("eventId",e.getEventId().toString(),"payload",payload));events.save(e);
 }
 private void publish(String routingKey,Booking b,String type,Object payload){
  EventEnvelope envelope=new EventEnvelope(UUID.randomUUID(),b.getId(),type,payload);
  // Send only once the booking is committed, so a fast reply can always find it.
  if(TransactionSynchronizationManager.isSynchronizationActive()){
   TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){
    @Override public void afterCommit(){rabbit.convertAndSend(RabbitConfig.EXCHANGE,routingKey,envelope);}
   });
  }else rabbit.convertAndSend(RabbitConfig.EXCHANGE,routingKey,envelope);
 }
 private BookingResponse toResponse(Booking b){
  List<BookingItemResponse> ri=b.getItems().stream().map(i->new BookingItemResponse(i.getId(),i.getType(),i.getReferenceId(),i.getPrice(),i.getStatus().name(),i.getProviderReservationId())).toList();
  return new BookingResponse(b.getId(),b.getUserId(),b.getStatus().name(),b.getTotalAmount(),b.getCurrency(),b.getFailureReason(),ri);
 }
}

package com.travelbook.hotel_service.service;

import com.travelbook.hotel_service.dto.*;
import com.travelbook.hotel_service.entity.*;
import com.travelbook.hotel_service.enums.HotelReservationStatus;
import com.travelbook.hotel_service.exception.Exceptions.ResourceNotFoundException;
import com.travelbook.hotel_service.repository.*;
import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HotelService {
    private static final Set<String> SORTABLE_HOTEL_FIELDS =
            Set.of("id", "name", "city", "country", "address", "stars");

    private final HotelRepository hotelRepository;
    private final RoomRepository roomRepository;
    private final HotelReservationRepository reservationRepository;

    public HotelService(HotelRepository hotelRepository,RoomRepository roomRepository,
                        HotelReservationRepository reservationRepository){
        this.hotelRepository=hotelRepository; this.roomRepository=roomRepository; this.reservationRepository=reservationRepository;
    }

    @Transactional public HotelResponse create(HotelRequest r){
        Hotel h=new Hotel(); apply(h,r); return toHotel(hotelRepository.save(h));
    }
    @Transactional public HotelResponse update(UUID id,HotelRequest r){
        Hotel h=hotelRepository.findById(id).orElseThrow(()->new ResourceNotFoundException("Hotel not found"));
        apply(h,r); return toHotel(hotelRepository.save(h));
    }
    @Transactional public void delete(UUID id){
        if(!hotelRepository.existsById(id)) throw new ResourceNotFoundException("Hotel not found");
        hotelRepository.deleteById(id);
    }
    @Transactional(readOnly=true)
    public Page<HotelResponse> list(Pageable p) {
        String unsupportedField = p.getSort().stream()
                .map(Sort.Order::getProperty)
                .filter(property -> !SORTABLE_HOTEL_FIELDS.contains(property))
                .findFirst()
                .orElse(null);
        if (unsupportedField != null) {
            throw new IllegalArgumentException(
                    "Unsupported hotel sort field '" + unsupportedField
                            + "'. Supported fields: id, name, city, country, address, stars.");
        }
        return hotelRepository.findAll(p).map(this::toHotel);
    }
    @Transactional(readOnly=true) public HotelResponse get(UUID id){return toHotel(hotelRepository.findById(id).orElseThrow(()->new ResourceNotFoundException("Hotel not found"))); }
    @Transactional(readOnly=true) public List<HotelResponse> search(String city,String country,Integer stars){
        return hotelRepository.findAll().stream()
                .filter(h->city==null||h.getCity().equalsIgnoreCase(city))
                .filter(h->country==null||h.getCountry().equalsIgnoreCase(country))
                .filter(h->stars==null||Objects.equals(h.getStars(),stars))
                .map(this::toHotel).toList();
    }
    @Transactional(readOnly=true) public List<RoomResponse> rooms(UUID hotelId){
        if(!hotelRepository.existsById(hotelId)) throw new ResourceNotFoundException("Hotel not found");
        return roomRepository.findByHotelId(hotelId).stream().map(r->new RoomResponse(r.getId(),r.getRoomType(),r.getRoomNumber(),r.getCapacity(),r.getAvailableRooms(),r.getPricePerNight())).toList();
    }
    @Transactional public HotelReservation reserve(HotelReservationRequest r){
        if(!r.checkOut().isAfter(r.checkIn())) throw new IllegalArgumentException("checkOut must be after checkIn");
        Room room=roomRepository.findForUpdate(r.roomId()).orElseThrow(()->new ResourceNotFoundException("Room not found"));
        int reserved=reservationRepository.reservedRooms(room.getId(),r.checkIn(),r.checkOut());
        int available=(room.getAvailableRooms()==null?0:room.getAvailableRooms())-reserved;
        if(available<r.rooms()) throw new IllegalArgumentException("Not enough rooms available");
        long nights=ChronoUnit.DAYS.between(r.checkIn(),r.checkOut());
        BigDecimal total=room.getPricePerNight().multiply(BigDecimal.valueOf(nights)).multiply(BigDecimal.valueOf(r.rooms()));
        HotelReservation reservation=new HotelReservation();
        reservation.setBookingId(r.bookingId()); reservation.setUserId(r.userId()); reservation.setRoom(room);
        reservation.setCheckIn(r.checkIn()); reservation.setCheckOut(r.checkOut()); reservation.setRooms(r.rooms());reservation.setGuests(r.guests());
        reservation.setTotalPrice(total); reservation.setCurrency(room.getCurrency()); reservation.setStatus(HotelReservationStatus.RESERVED);
        return reservationRepository.save(reservation);
    }
    @Transactional public HotelReservation cancel(UUID id){
        HotelReservation r=reservationRepository.findById(id).orElseThrow(()->new ResourceNotFoundException("Hotel reservation not found"));
        r.setStatus(HotelReservationStatus.CANCELLED); return reservationRepository.save(r);
    }
    @Transactional(readOnly=true) public HotelReservation getReservation(UUID id){return reservationRepository.findById(id).orElseThrow(()->new ResourceNotFoundException("Hotel reservation not found")); }
    private void apply(Hotel h,HotelRequest r){h.setName(r.name());h.setCity(r.city());h.setCountry(r.country());h.setAddress(r.address());h.setStars(r.stars());}
    private HotelResponse toHotel(Hotel h){return new HotelResponse(h.getId(),h.getName(),h.getCity(),h.getCountry(),h.getAddress(),h.getStars());}
}

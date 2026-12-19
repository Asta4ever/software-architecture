package com.travelbook.hotel_service;

import static org.junit.jupiter.api.Assertions.*;

import com.travelbook.hotel_service.entity.Hotel;
import com.travelbook.hotel_service.entity.HotelProvider;
import com.travelbook.hotel_service.entity.HotelReservation;
import com.travelbook.hotel_service.entity.Room;
import com.travelbook.hotel_service.enums.HotelReservationStatus;
import com.travelbook.hotel_service.repository.HotelProviderRepository;
import com.travelbook.hotel_service.repository.HotelRepository;
import com.travelbook.hotel_service.repository.HotelReservationRepository;
import com.travelbook.hotel_service.repository.RoomRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
class DatabaseEntityMappingTest {
    @Autowired private HotelRepository hotels;
    @Autowired private HotelProviderRepository providers;
    @Autowired private RoomRepository rooms;
    @Autowired private HotelReservationRepository reservations;

    @Test
    @Transactional
    void persistsHotelProviderRoomAndReservation() {
        HotelProvider provider = new HotelProvider();
        provider.setName("Mapping Test Provider");
        provider = providers.saveAndFlush(provider);

        Hotel hotel = new Hotel();
        hotel.setProvider(provider);
        hotel.setName("Mapping Test Hotel");
        hotel.setCity("Paris");
        hotel.setCountry("France");
        hotel = hotels.saveAndFlush(hotel);

        Room room = new Room();
        room.setHotel(hotel);
        room.setRoomType("Standard");
        room.setPricePerNight(new BigDecimal("80.00"));
        room.setCurrency("EUR");
        room.setCapacity(2);
        room.setAvailableRooms(2);
        room = rooms.saveAndFlush(room);

        LocalDate checkIn = LocalDate.now().plusDays(10);
        HotelReservation reservation = new HotelReservation();
        reservation.setBookingId(UUID.randomUUID());
        reservation.setRoom(room);
        reservation.setCheckIn(checkIn);
        reservation.setCheckOut(checkIn.plusDays(2));
        reservation.setGuests(2);
        reservation.setRooms(1);
        reservation.setTotalPrice(new BigDecimal("160.00"));
        reservation.setCurrency(room.getCurrency());
        reservation.setStatus(HotelReservationStatus.PENDING);
        reservation = reservations.saveAndFlush(reservation);
        assertEquals(room.getId(), reservations.findById(reservation.getId()).orElseThrow().getRoom().getId());
        assertEquals(1, reservations.reservedRooms(room.getId(), checkIn, checkIn.plusDays(2)));

        reservations.delete(reservation);
        rooms.delete(room);
        hotels.delete(hotel);
        providers.delete(provider);
        providers.flush();
    }
}

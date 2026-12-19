package com.travelbook.booking_service;

import static org.junit.jupiter.api.Assertions.*;

import com.travelbook.booking_service.entity.Booking;
import com.travelbook.booking_service.entity.BookingEvent;
import com.travelbook.booking_service.entity.BookingItem;
import com.travelbook.booking_service.enums.BookingItemStatus;
import com.travelbook.booking_service.enums.BookingItemType;
import com.travelbook.booking_service.enums.BookingStatus;
import com.travelbook.booking_service.repository.BookingEventRepository;
import com.travelbook.booking_service.repository.BookingItemRepository;
import com.travelbook.booking_service.repository.BookingRepository;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
class DatabaseEntityMappingTest {
    @Autowired private BookingRepository bookings;
    @Autowired private BookingItemRepository items;
    @Autowired private BookingEventRepository events;

    @Test
    @Transactional
    void persistsBookingItemAndJsonEventAgainstExistingTables() {
        Booking booking = new Booking();
        booking.setUserId(UUID.randomUUID());
        booking.setBookingReference("IT-" + UUID.randomUUID());
        booking.setTotalAmount(new BigDecimal("24.50"));
        booking.setCurrency("EUR");
        booking.setStatus(BookingStatus.PENDING);
        booking = bookings.saveAndFlush(booking);

        BookingItem item = new BookingItem();
        item.setBooking(booking);
        item.setType(BookingItemType.FLIGHT);
        item.setPrice(new BigDecimal("24.50"));
        item.setCurrency("EUR");
        item.setStatus(BookingItemStatus.PENDING);
        item = items.saveAndFlush(item);
        assertNotNull(items.findById(item.getId()).orElseThrow().getId());

        String eventId = UUID.randomUUID().toString();
        BookingEvent event = new BookingEvent();
        event.setBooking(booking);
        event.setEventType("DatabaseMappingTest");
        event.setEventData(Map.of("eventId", eventId, "payload", Map.of("checked", true)));
        event = events.saveAndFlush(event);
        assertEquals(1L, events.countByEventId(eventId));
        assertEquals(1, events.findByBookingIdOrderByCreatedAtAsc(booking.getId()).size());

        booking.setStatus(BookingStatus.CONFIRMED);
        bookings.saveAndFlush(booking);
        assertEquals(BookingStatus.CONFIRMED, bookings.findById(booking.getId()).orElseThrow().getStatus());

        events.delete(event);
        items.delete(item);
        bookings.delete(booking);
        bookings.flush();
    }
}

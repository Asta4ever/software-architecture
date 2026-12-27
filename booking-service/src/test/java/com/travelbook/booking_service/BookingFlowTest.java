package com.travelbook.booking_service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.travelbook.booking_service.dto.BookingDtos.*;
import com.travelbook.booking_service.entity.*;
import com.travelbook.booking_service.enums.*;
import com.travelbook.booking_service.messaging.EventEnvelope;
import com.travelbook.booking_service.repository.*;
import com.travelbook.booking_service.service.BookingService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

class BookingFlowTest {
    private final BookingRepository bookings = mock(BookingRepository.class);
    private final BookingItemRepository items = mock(BookingItemRepository.class);
    private final RabbitTemplate rabbit = mock(RabbitTemplate.class);
    private final BookingService service =
            new BookingService(bookings, items, mock(BookingEventRepository.class), rabbit);
    private final UUID id = UUID.randomUUID();
    private Booking booking;

    @BeforeEach
    void createTrip() {
        when(bookings.save(any())).thenAnswer(call -> {
            booking = call.getArgument(0);
            booking.setId(id);
            return booking;
        });
        when(items.save(any())).thenAnswer(call -> call.getArgument(0));
        when(bookings.findById(id)).thenAnswer(call -> Optional.of(booking));
        LocalDate in = LocalDate.of(2027, 7, 1);
        service.create(new CreateBookingRequest(UUID.randomUUID(), "EUR",
                new FlightSelection(UUID.randomUUID(), 1, "Test Passenger", null, new BigDecimal("100.00")),
                new HotelSelection(UUID.randomUUID(), in, in.plusDays(3), 1, 2, new BigDecimal("300.00")),
                new CarSelection(UUID.randomUUID(), in, in.plusDays(3), null, null, new BigDecimal("90.00"))));
    }

    private void confirm(BookingItemType type, String price, String currency) {
        service.confirmReservation(id, type, UUID.randomUUID(), new BigDecimal(price), currency);
    }

    private void verifySent(String routingKey, int count) {
        verify(rabbit, times(count)).convertAndSend(anyString(), eq(routingKey), any(EventEnvelope.class));
    }

    @Test
    void asksEachSupplierOnce() {
        verifySent("flight.reservation.requested", 1);
        verifySent("hotel.reservation.requested", 1);
        verifySent("car.reservation.requested", 1);
    }

    @Test
    void chargesSupplierPricesThenConfirms() {
        confirm(BookingItemType.FLIGHT, "100.00", "EUR");
        confirm(BookingItemType.HOTEL, "280.00", "EUR");
        verifySent("payment.requested", 0);
        confirm(BookingItemType.CAR, "90.00", "EUR");
        verifySent("payment.requested", 1);
        assertEquals(new BigDecimal("470.00"), booking.getTotalAmount());
        service.confirmPayment(id);
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
    }

    @Test
    void refusesAHigherPrice() {
        confirm(BookingItemType.FLIGHT, "150.00", "EUR");
        confirm(BookingItemType.HOTEL, "300.00", "EUR");
        confirm(BookingItemType.CAR, "90.00", "EUR");
        verifySent("payment.requested", 0);
        assertNotEquals(BookingStatus.CONFIRMED, booking.getStatus());
        assertTrue(booking.getFailureReason().contains("price rose"));
    }

    @Test
    void refusesAnotherCurrency() {
        confirm(BookingItemType.FLIGHT, "100.00", "USD");
        assertTrue(booking.getFailureReason().contains("currency"));
    }

    @Test
    void neverChargesACancelledTrip() {
        service.cancel(id);
        confirm(BookingItemType.FLIGHT, "100.00", "EUR");
        confirm(BookingItemType.HOTEL, "300.00", "EUR");
        confirm(BookingItemType.CAR, "90.00", "EUR");
        verifySent("payment.requested", 0);
        service.confirmPayment(id);
        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
    }

    private void verifyCancellations(int flight, int hotel, int car) {
        verifySent("flight.cancellation.requested", flight);
        verifySent("hotel.cancellation.requested", hotel);
        verifySent("car.cancellation.requested", car);
    }

    @Test
    void releasesEveryReservationWhenOneSupplierFails() {
        confirm(BookingItemType.HOTEL, "300.00", "EUR");
        service.failService(id, "FlightReservationFailed", UUID.randomUUID());
        verifyCancellations(0, 1, 0);
        assertEquals(BookingStatus.FAILED, booking.getStatus());
    }

    @Test
    void releasesAReservationThatArrivesAfterTheFailure() {
        service.failService(id, "FlightReservationFailed", UUID.randomUUID());
        confirm(BookingItemType.CAR, "90.00", "EUR");
        verifyCancellations(0, 0, 1);
        assertEquals(BookingStatus.FAILED, booking.getStatus());
    }

    @Test
    void refundsAPaymentThatArrivesAfterCancellation() {
        service.cancel(id);
        service.confirmPayment(id);
        verifySent("payment.refund.requested", 1);
    }

    @Test
    void keepsTheReservationOfAConfirmedTrip() {
        confirm(BookingItemType.FLIGHT, "100.00", "EUR");
        confirm(BookingItemType.HOTEL, "300.00", "EUR");
        confirm(BookingItemType.CAR, "90.00", "EUR");
        service.confirmPayment(id);
        UUID first = booking.getItems().get(0).getProviderReservationId();
        confirm(BookingItemType.FLIGHT, "100.00", "EUR");
        assertEquals(first, booking.getItems().get(0).getProviderReservationId());
    }
}

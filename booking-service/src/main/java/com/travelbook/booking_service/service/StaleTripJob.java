package com.travelbook.booking_service.service;

import com.travelbook.booking_service.enums.BookingStatus;
import com.travelbook.booking_service.repository.BookingRepository;
import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Gives up a trip whose suppliers never answered, so that nothing stays reserved for ever. */
@Component
public class StaleTripJob {
    private final BookingRepository bookings;
    private final BookingService service;
    private final Duration maxWait;

    public StaleTripJob(BookingRepository bookings, BookingService service,
                        @Value("${travelbook.booking.max-wait:5m}") Duration maxWait) {
        this.bookings = bookings;
        this.service = service;
        this.maxWait = maxWait;
    }

    @Scheduled(fixedDelayString = "${travelbook.booking.check-every:10s}")
    public void failStaleTrips() {
        for (var booking : bookings.findByStatusAndCreatedAtBefore(BookingStatus.PENDING, Instant.now().minus(maxWait))) {
            service.failService(booking.getId(), "Suppliers did not answer within " + maxWait.toSeconds() + " s",
                    booking.getId());
        }
    }
}

package dev.viren.maidbooking.booking.request;

import dev.viren.maidbooking.booking.BookingType;
import dev.viren.maidbooking.maid.ServiceType;
import java.time.Duration;
import java.time.Instant;

public record ScheduledBookingRequest(
        String customerId, String maidId, ServiceType serviceType, Instant startAt, Duration duration)
        implements BookingRequest {

    @Override
    public BookingType type() {
        return BookingType.SCHEDULED;
    }
}

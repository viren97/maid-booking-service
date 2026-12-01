package dev.viren.maidbooking.booking.request;

import dev.viren.maidbooking.booking.BookingType;
import dev.viren.maidbooking.maid.ServiceType;
import java.time.Duration;

public record InstantBookingRequest(String customerId, String maidId, ServiceType serviceType, Duration duration)
        implements BookingRequest {

    @Override
    public BookingType type() {
        return BookingType.INSTANT;
    }
}

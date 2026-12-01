package dev.viren.maidbooking.booking.request;

import dev.viren.maidbooking.booking.BookingType;
import dev.viren.maidbooking.common.time.RecurrenceRule;
import dev.viren.maidbooking.maid.ServiceType;

public record RecurringBookingRequest(String customerId, String maidId, ServiceType serviceType, RecurrenceRule recurrence)
        implements BookingRequest {

    @Override
    public BookingType type() {
        return BookingType.RECURRING;
    }
}

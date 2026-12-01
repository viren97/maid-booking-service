package dev.viren.maidbooking.booking.request;

import dev.viren.maidbooking.booking.BookingType;
import dev.viren.maidbooking.maid.ServiceType;

/** What every booking request has in common; each type adds what it needs to place its visits. */
public sealed interface BookingRequest
        permits InstantBookingRequest, ScheduledBookingRequest, RecurringBookingRequest {

    BookingType type();

    String customerId();

    String maidId();

    ServiceType serviceType();
}

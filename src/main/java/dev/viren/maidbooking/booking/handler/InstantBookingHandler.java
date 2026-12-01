package dev.viren.maidbooking.booking.handler;

import dev.viren.maidbooking.booking.BookingType;
import dev.viren.maidbooking.booking.request.BookingRequest;
import dev.viren.maidbooking.booking.request.InstantBookingRequest;
import dev.viren.maidbooking.common.time.TimeRange;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Component;

/** One visit starting now (to the minute). Availability then decides whether the maid is free right now. */
@Component
public class InstantBookingHandler implements BookingTypeHandler {

    private final Clock clock;

    public InstantBookingHandler(Clock clock) {
        this.clock = clock;
    }

    @Override
    public BookingType key() {
        return BookingType.INSTANT;
    }

    @Override
    public List<TimeRange> visitTimes(BookingRequest request) {
        InstantBookingRequest instant = (InstantBookingRequest) request;
        Durations.requirePositive(instant.duration());
        return List.of(TimeRange.of(clock.instant().truncatedTo(ChronoUnit.MINUTES), instant.duration()));
    }
}

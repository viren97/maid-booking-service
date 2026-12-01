package dev.viren.maidbooking.booking.handler;

import dev.viren.maidbooking.booking.BookingType;
import dev.viren.maidbooking.booking.request.BookingRequest;
import dev.viren.maidbooking.booking.request.ScheduledBookingRequest;
import dev.viren.maidbooking.common.error.DomainException;
import dev.viren.maidbooking.common.time.TimeRange;
import java.time.Clock;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** One visit at a chosen time, which must be in the future. */
@Component
@RequiredArgsConstructor
public class ScheduledBookingHandler implements BookingTypeHandler {

    private final Clock clock;

    @Override
    public BookingType key() {
        return BookingType.SCHEDULED;
    }

    @Override
    public List<TimeRange> visitTimes(BookingRequest request) {
        ScheduledBookingRequest scheduled = (ScheduledBookingRequest) request;
        Durations.requirePositive(scheduled.duration());
        if (!scheduled.startAt().isAfter(clock.instant())) {
            throw DomainException.validation("startAt must be in the future");
        }
        return List.of(TimeRange.of(scheduled.startAt(), scheduled.duration()));
    }
}

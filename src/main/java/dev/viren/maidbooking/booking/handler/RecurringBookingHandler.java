package dev.viren.maidbooking.booking.handler;

import dev.viren.maidbooking.booking.BookingType;
import dev.viren.maidbooking.booking.request.BookingRequest;
import dev.viren.maidbooking.booking.request.RecurringBookingRequest;
import dev.viren.maidbooking.common.error.DomainException;
import dev.viren.maidbooking.common.time.TimeRange;
import dev.viren.maidbooking.config.AppProperties;
import java.time.Clock;
import java.time.ZoneId;
import java.util.List;
import org.springframework.stereotype.Component;

/** One visit per matching date of the repeating slot; every visit must be in the future. */
@Component
public class RecurringBookingHandler implements BookingTypeHandler {

    private final Clock clock;
    private final ZoneId zone;

    public RecurringBookingHandler(Clock clock, AppProperties properties) {
        this.clock = clock;
        this.zone = properties.zoneId();
    }

    @Override
    public BookingType key() {
        return BookingType.RECURRING;
    }

    @Override
    public List<TimeRange> visitTimes(BookingRequest request) {
        List<TimeRange> visits = ((RecurringBookingRequest) request).recurrence().expand(zone);
        if (!visits.get(0).start().isAfter(clock.instant())) {
            throw DomainException.validation("the first visit (" + visits.get(0).start() + ") must be in the future");
        }
        return visits;
    }
}

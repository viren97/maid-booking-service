package dev.viren.maidbooking.booking.handler;

import dev.viren.maidbooking.booking.BookingType;
import dev.viren.maidbooking.booking.request.BookingRequest;
import dev.viren.maidbooking.common.strategy.Keyed;
import dev.viren.maidbooking.common.time.TimeRange;
import java.util.List;

/**
 * Strategy for one booking type: validates its request and works out the visit times. Everything after that
 * (availability, pricing, saving, paying, cancelling) is shared, so a new booking type is one new handler bean.
 */
public interface BookingTypeHandler extends Keyed<BookingType> {

    List<TimeRange> visitTimes(BookingRequest request);
}

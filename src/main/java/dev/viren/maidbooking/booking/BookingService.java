package dev.viren.maidbooking.booking;

import dev.viren.maidbooking.booking.handler.BookingTypeHandler;
import dev.viren.maidbooking.booking.request.BookingRequest;
import dev.viren.maidbooking.common.error.DomainException;
import dev.viren.maidbooking.common.strategy.StrategyRegistry;
import dev.viren.maidbooking.common.time.TimeRange;
import dev.viren.maidbooking.maid.Maid;
import dev.viren.maidbooking.maid.MaidService;
import dev.viren.maidbooking.pricing.PricingStrategy;
import dev.viren.maidbooking.schedule.AvailabilityService;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class BookingService {

    private final StrategyRegistry<BookingType, BookingTypeHandler> handlers;
    private final MaidService maidService;
    private final AvailabilityService availability;
    private final PricingStrategy pricing;
    private final BookingRepository bookings;
    private final Clock clock;

    public BookingService(List<BookingTypeHandler> handlers, MaidService maidService, AvailabilityService availability,
                          PricingStrategy pricing, BookingRepository bookings, Clock clock) {
        this.handlers = StrategyRegistry.of(BookingType.class, handlers);
        this.maidService = maidService;
        this.availability = availability;
        this.pricing = pricing;
        this.bookings = bookings;
        this.clock = clock;
    }

    /**
     * Works out the visit times for the booking type, prices each visit, then reserves every visit in the maid's
     * schedule in one step. If any visit can't be taken, nothing is reserved or saved (409 with the clashing visits).
     */
    public Booking create(BookingRequest request) {
        Maid maid = maidService.get(request.maidId());
        if (!maid.offers(request.serviceType())) {
            throw DomainException.validation("Maid " + maid.id() + " does not offer " + request.serviceType());
        }
        List<TimeRange> visitTimes = handlers.get(request.type()).visitTimes(request);

        String bookingId = UUID.randomUUID().toString();
        List<Occurrence> occurrences = visitTimes.stream()
                .map(range -> new Occurrence(UUID.randomUUID().toString(), bookingId, range,
                        pricing.price(maid, request.serviceType(), range)))
                .toList();
        Booking booking = new Booking(bookingId, request.customerId(), maid.id(), request.serviceType(), request.type(),
                occurrences, clock.instant());

        availability.reserve(maid, occurrences.stream().map(Occurrence::toReservation).toList());
        return bookings.save(booking);
    }

    public Booking get(String id) {
        return bookings.findById(id).orElseThrow(() -> DomainException.notFound("Booking", id));
    }
}

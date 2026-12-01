package dev.viren.maidbooking.support;

import static dev.viren.maidbooking.support.TestData.IST;

import dev.viren.maidbooking.booking.Booking;
import dev.viren.maidbooking.booking.BookingService;
import dev.viren.maidbooking.booking.InMemoryBookingRepository;
import dev.viren.maidbooking.booking.handler.InstantBookingHandler;
import dev.viren.maidbooking.booking.handler.RecurringBookingHandler;
import dev.viren.maidbooking.booking.handler.ScheduledBookingHandler;
import dev.viren.maidbooking.booking.request.RecurringBookingRequest;
import dev.viren.maidbooking.common.money.Money;
import dev.viren.maidbooking.common.time.RecurrenceRule;
import dev.viren.maidbooking.config.AppProperties;
import dev.viren.maidbooking.maid.InMemoryMaidRepository;
import dev.viren.maidbooking.maid.MaidService;
import dev.viren.maidbooking.maid.ServiceType;
import dev.viren.maidbooking.payment.PaymentMethod;
import dev.viren.maidbooking.payment.gateway.GatewayResult;
import dev.viren.maidbooking.payment.gateway.MockPaymentGateway;
import dev.viren.maidbooking.payment.gateway.PaymentGateway;
import dev.viren.maidbooking.pricing.StandardPricingStrategy;
import dev.viren.maidbooking.schedule.AvailabilityService;
import dev.viren.maidbooking.schedule.InMemoryMaidScheduleRepository;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * The real services wired over in-memory storage, without Spring, with "now" fixed at Tuesday 1 Dec 2026 12:00 IST.
 * One maid, "asha", works Mon–Sat 08:00–14:00 and charges ₹300/h for cleaning.
 */
public class TestServices {

    public final Clock clock = Clock.fixed(FixedClockConfig.NOW, IST);
    public final AppProperties properties = new AppProperties("Asia/Kolkata");
    public final InMemoryMaidRepository maids = new InMemoryMaidRepository();
    public final InMemoryMaidScheduleRepository schedules = new InMemoryMaidScheduleRepository();
    public final InMemoryBookingRepository bookings = new InMemoryBookingRepository();
    public final AvailabilityService availability = new AvailabilityService(schedules, properties);
    public final CountingGateway gateway = new CountingGateway();
    public final BookingService bookingService = new BookingService(
            List.of(new InstantBookingHandler(clock), new ScheduledBookingHandler(clock),
                    new RecurringBookingHandler(clock, properties)),
            new MaidService(maids), availability, new StandardPricingStrategy(), bookings, clock);

    public TestServices() {
        maids.save(TestData.maid("asha"));
    }

    /** Asha, cleaning, Mondays 09:00–11:00 for {@code weeks} weeks from 7 Dec: ₹600 per visit. */
    public Booking bookMondays(int weeks) {
        return bookingService.create(new RecurringBookingRequest("cust-42", "asha", ServiceType.CLEANING,
                new RecurrenceRule(EnumSet.of(DayOfWeek.MONDAY), LocalTime.of(9, 0), Duration.ofHours(2),
                        TestData.MONDAY, TestData.MONDAY.plusWeeks(weeks - 1))));
    }

    /**
     * The mock gateway, counting how many charges reach it. {@link #onCharge} runs inside each call (to look at what
     * was saved before the call); {@link #unavailable} makes the call throw, like a timeout.
     */
    public static class CountingGateway implements PaymentGateway {
        private final MockPaymentGateway delegate = new MockPaymentGateway();
        public final AtomicInteger charges = new AtomicInteger();
        public volatile Consumer<String> onCharge = reference -> { };
        public volatile boolean unavailable;

        @Override
        public GatewayResult charge(String reference, Money amount, PaymentMethod method, String account) {
            charges.incrementAndGet();
            onCharge.accept(reference);
            if (unavailable) {
                throw new IllegalStateException("gateway timed out");
            }
            return delegate.charge(reference, amount, method, account);
        }
    }
}

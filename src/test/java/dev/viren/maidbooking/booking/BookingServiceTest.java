package dev.viren.maidbooking.booking;

import static dev.viren.maidbooking.support.TestData.IST;
import static dev.viren.maidbooking.support.TestData.MONDAY;
import static dev.viren.maidbooking.support.TestData.visit;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.viren.maidbooking.booking.handler.InstantBookingHandler;
import dev.viren.maidbooking.booking.handler.RecurringBookingHandler;
import dev.viren.maidbooking.booking.handler.ScheduledBookingHandler;
import dev.viren.maidbooking.booking.request.InstantBookingRequest;
import dev.viren.maidbooking.booking.request.RecurringBookingRequest;
import dev.viren.maidbooking.booking.request.ScheduledBookingRequest;
import dev.viren.maidbooking.common.error.DomainException;
import dev.viren.maidbooking.common.error.ErrorCode;
import dev.viren.maidbooking.common.error.SlotUnavailableException;
import dev.viren.maidbooking.common.money.Money;
import dev.viren.maidbooking.common.time.RecurrenceRule;
import dev.viren.maidbooking.common.time.TimeRange;
import dev.viren.maidbooking.config.AppProperties;
import dev.viren.maidbooking.maid.Gender;
import dev.viren.maidbooking.maid.InMemoryMaidRepository;
import dev.viren.maidbooking.maid.Locality;
import dev.viren.maidbooking.maid.Maid;
import dev.viren.maidbooking.maid.MaidService;
import dev.viren.maidbooking.maid.Rating;
import dev.viren.maidbooking.maid.ServiceType;
import dev.viren.maidbooking.maid.WeeklyAvailability;
import dev.viren.maidbooking.pricing.StandardPricingStrategy;
import dev.viren.maidbooking.schedule.AvailabilityService;
import dev.viren.maidbooking.schedule.InMemoryMaidScheduleRepository;
import dev.viren.maidbooking.schedule.Reservation;
import dev.viren.maidbooking.support.TestData;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BookingServiceTest {

    /** Tuesday 1 Dec 2026, 12:00 IST. */
    private final Clock clock = Clock.fixed(TestData.MONDAY.minusDays(6).atTime(12, 0).atZone(IST).toInstant(), IST);
    private final AppProperties properties = new AppProperties("Asia/Kolkata");
    private final InMemoryMaidRepository maids = new InMemoryMaidRepository();
    private final InMemoryMaidScheduleRepository schedules = new InMemoryMaidScheduleRepository();
    private final InMemoryBookingRepository bookings = new InMemoryBookingRepository();
    private final BookingService service = new BookingService(
            List.of(new InstantBookingHandler(clock), new ScheduledBookingHandler(clock),
                    new RecurringBookingHandler(clock, properties)),
            new MaidService(maids), new AvailabilityService(schedules, properties), new StandardPricingStrategy(),
            bookings, clock);

    {
        maids.save(TestData.maid("asha"));   // Mon–Sat 08:00–14:00, cleaning ₹300/h
    }

    private RecurringBookingRequest mondays(String maidId) {
        return new RecurringBookingRequest("cust-42", maidId, ServiceType.CLEANING, new RecurrenceRule(
                EnumSet.of(DayOfWeek.MONDAY), LocalTime.of(9, 0), Duration.ofHours(2), MONDAY, MONDAY.plusWeeks(3)));
    }

    @Test
    void create_recurring_pricesEachVisitReservesAllAndSaves() {
        Booking booking = service.create(mondays("asha"));

        assertThat(booking.occurrences()).hasSize(4)
                .allSatisfy(visit -> {
                    assertThat(visit.price()).isEqualTo(Money.ofRupees("600.00"));
                    assertThat(visit.status()).isEqualTo(OccurrenceStatus.PENDING_PAYMENT);
                });
        assertThat(booking.totalAmount()).isEqualTo(Money.ofRupees("2400.00"));
        assertThat(schedules.forMaid("asha").reservations()).hasSize(4);
        assertThat(bookings.findById(booking.id())).containsSame(booking);
    }

    @Test
    void create_oneRecurringDateClashes_rejectsWholeBookingAndSavesNothing() {
        TimeRange taken = visit(MONDAY.plusWeeks(2), "10:00", "11:00");
        schedules.forMaid("asha").reserveAll(List.of(new Reservation("other", taken)));

        assertThatThrownBy(() -> service.create(mondays("asha")))
                .isInstanceOfSatisfying(SlotUnavailableException.class, ex ->
                        assertThat(ex.conflicts()).containsExactly(visit(MONDAY.plusWeeks(2), "09:00", "11:00")));
        assertThat(schedules.forMaid("asha").reservations()).extracting(Reservation::occurrenceId).containsExactly("other");
        assertThat(bookings.findAll()).isEmpty();
    }

    @Test
    void create_scheduledOutsideWorkingHours_isRejected() {
        TimeRange evening = visit(MONDAY, "18:00", "19:00");

        assertThatThrownBy(() -> service.create(new ScheduledBookingRequest("c", "asha", ServiceType.CLEANING,
                evening.start(), Duration.ofHours(1))))
                .isInstanceOf(SlotUnavailableException.class);
    }

    @Test
    void create_instantNow_succeedsWhenMaidIsWorking() {
        // clock is Tuesday 12:00; Asha works until 14:00
        Booking booking = service.create(new InstantBookingRequest("c", "asha", ServiceType.CLEANING, Duration.ofHours(1)));

        assertThat(booking.type()).isEqualTo(BookingType.INSTANT);
        assertThat(booking.occurrences()).singleElement()
                .satisfies(visit -> assertThat(visit.range().start()).isEqualTo(clock.instant()));
    }

    @Test
    void create_serviceTheMaidDoesNotOffer_isRejected() {
        maids.save(new Maid("cook", "Ravi", Gender.MALE, new Locality("koramangala"), new Rating(4.0), Set.of(),
                Map.of(ServiceType.COOKING, Money.ofRupees("400.00")),
                new WeeklyAvailability(TestData.mondayToSaturday("08:00", "14:00"))));

        assertThatThrownBy(() -> service.create(mondays("cook")))
                .isInstanceOfSatisfying(DomainException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.VALIDATION_FAILED));
    }

    @Test
    void create_unknownMaid_isNotFound() {
        assertThatThrownBy(() -> service.create(mondays("ghost")))
                .isInstanceOfSatisfying(DomainException.class, ex -> assertThat(ex.code()).isEqualTo(ErrorCode.NOT_FOUND));
    }

    @Test
    void get_unknownBooking_isNotFound() {
        assertThatThrownBy(() -> service.get("nope"))
                .isInstanceOfSatisfying(DomainException.class, ex -> assertThat(ex.code()).isEqualTo(ErrorCode.NOT_FOUND));
    }
}

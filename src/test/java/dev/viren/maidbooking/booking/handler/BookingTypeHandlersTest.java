package dev.viren.maidbooking.booking.handler;

import static dev.viren.maidbooking.support.TestData.IST;
import static dev.viren.maidbooking.support.TestData.MONDAY;
import static dev.viren.maidbooking.support.TestData.visit;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.viren.maidbooking.booking.request.InstantBookingRequest;
import dev.viren.maidbooking.booking.request.RecurringBookingRequest;
import dev.viren.maidbooking.booking.request.ScheduledBookingRequest;
import dev.viren.maidbooking.common.error.DomainException;
import dev.viren.maidbooking.common.time.RecurrenceRule;
import dev.viren.maidbooking.common.time.TimeRange;
import dev.viren.maidbooking.config.AppProperties;
import dev.viren.maidbooking.maid.ServiceType;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.util.EnumSet;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class BookingTypeHandlersTest {

    /** Monday 7 Dec 2026, 09:15:42 IST. */
    private static final Instant NOW = MONDAY.atTime(9, 15, 42).atZone(IST).toInstant();
    private final Clock clock = Clock.fixed(NOW, IST);

    @Nested
    class Instant_ {
        private final InstantBookingHandler handler = new InstantBookingHandler(clock);

        @Test
        void visitStartsNowTruncatedToTheMinute() {
            var visits = handler.visitTimes(new InstantBookingRequest("c", "m", ServiceType.CLEANING, Duration.ofMinutes(60)));

            assertThat(visits).containsExactly(visit(MONDAY, "09:15", "10:15"));
        }

        @Test
        void zeroDuration_isRejected() {
            assertThatThrownBy(() -> handler.visitTimes(new InstantBookingRequest("c", "m", ServiceType.CLEANING, Duration.ZERO)))
                    .isInstanceOf(DomainException.class);
        }
    }

    @Nested
    class Scheduled {
        private final ScheduledBookingHandler handler = new ScheduledBookingHandler(clock);

        @Test
        void futureStart_givesOneVisit() {
            TimeRange expected = visit(MONDAY.plusDays(2), "10:00", "11:00");

            var visits = handler.visitTimes(new ScheduledBookingRequest("c", "m", ServiceType.CLEANING,
                    expected.start(), Duration.ofHours(1)));

            assertThat(visits).containsExactly(expected);
        }

        @Test
        void startInThePast_isRejected() {
            Instant earlierToday = visit(MONDAY, "08:00", "09:00").start();

            assertThatThrownBy(() -> handler.visitTimes(new ScheduledBookingRequest("c", "m", ServiceType.CLEANING,
                    earlierToday, Duration.ofHours(1))))
                    .isInstanceOf(DomainException.class)
                    .hasMessageContaining("must be in the future");
        }
    }

    @Nested
    class Recurring {
        private final RecurringBookingHandler handler = new RecurringBookingHandler(clock, new AppProperties("Asia/Kolkata"));

        private RecurringBookingRequest request(LocalTime startTime, java.time.LocalDate from) {
            return new RecurringBookingRequest("c", "m", ServiceType.CLEANING, new RecurrenceRule(
                    EnumSet.of(DayOfWeek.MONDAY), startTime, Duration.ofHours(2), from, from.plusWeeks(3)));
        }

        @Test
        void givesOneVisitPerMatchingDate() {
            var visits = handler.visitTimes(request(LocalTime.of(10, 0), MONDAY));

            assertThat(visits).hasSize(4).first().isEqualTo(visit(MONDAY, "10:00", "12:00"));
        }

        @Test
        void firstVisitAlreadyStarted_isRejected() {
            assertThatThrownBy(() -> handler.visitTimes(request(LocalTime.of(9, 0), MONDAY)))
                    .isInstanceOf(DomainException.class)
                    .hasMessageContaining("must be in the future");
        }
    }
}

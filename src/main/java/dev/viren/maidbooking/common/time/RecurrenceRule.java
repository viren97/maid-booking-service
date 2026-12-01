package dev.viren.maidbooking.common.time;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * A repeating slot: the same time on chosen weekdays between two dates, e.g. every Monday and Wednesday 09:00–11:00
 * from 7 to 30 December. Expanded up front into concrete visits, so availability, payment and cancellation all work
 * on ordinary dated visits. An end date is required and the span is capped, so expansion is always bounded.
 */
public record RecurrenceRule(
        Set<DayOfWeek> daysOfWeek,
        LocalTime startTime,
        Duration duration,
        LocalDate fromDate,
        LocalDate untilDate) {

    public static final int MAX_SPAN_DAYS = 90;

    public RecurrenceRule {
        Objects.requireNonNull(startTime, "startTime");
        Objects.requireNonNull(duration, "duration");
        Objects.requireNonNull(fromDate, "fromDate");
        Objects.requireNonNull(untilDate, "untilDate");
        if (daysOfWeek == null || daysOfWeek.isEmpty()) {
            throw new IllegalArgumentException("daysOfWeek must not be empty");
        }
        if (duration.isZero() || duration.isNegative()) {
            throw new IllegalArgumentException("duration must be positive");
        }
        if (untilDate.isBefore(fromDate)) {
            throw new IllegalArgumentException("untilDate must not be before fromDate");
        }
        if (fromDate.plusDays(MAX_SPAN_DAYS).isBefore(untilDate)) {
            throw new IllegalArgumentException("a recurring booking can span at most " + MAX_SPAN_DAYS + " days");
        }
        daysOfWeek = Set.copyOf(EnumSet.copyOf(daysOfWeek));
    }

    /** One visit per matching date, in date order. */
    public List<TimeRange> expand(ZoneId zone) {
        List<TimeRange> visits = new ArrayList<>();
        for (LocalDate date = fromDate; !date.isAfter(untilDate); date = date.plusDays(1)) {
            if (daysOfWeek.contains(date.getDayOfWeek())) {
                visits.add(TimeRange.of(date.atTime(startTime).atZone(zone).toInstant(), duration));
            }
        }
        if (visits.isEmpty()) {
            throw new IllegalArgumentException("no " + daysOfWeek + " between " + fromDate + " and " + untilDate);
        }
        return visits;
    }
}

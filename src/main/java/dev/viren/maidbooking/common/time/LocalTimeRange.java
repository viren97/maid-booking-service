package dev.viren.maidbooking.common.time;

import java.time.LocalTime;
import java.util.Objects;

/** A window within one day, e.g. 08:00–14:00. Windows never cross midnight. */
public record LocalTimeRange(LocalTime from, LocalTime to) {

    public LocalTimeRange {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (!from.isBefore(to)) {
            throw new IllegalArgumentException("from must be before to: " + from + " / " + to);
        }
    }

    /** True if {@code [start, end)} lies fully inside this window. */
    public boolean contains(LocalTime start, LocalTime end) {
        return !start.isBefore(from) && !end.isAfter(to) && start.isBefore(end);
    }
}

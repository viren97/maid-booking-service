package dev.viren.maidbooking.maid;

import dev.viren.maidbooking.common.time.LocalTimeRange;
import java.time.DayOfWeek;
import java.util.Objects;

/** One weekly working window, e.g. Monday 08:00–14:00. */
public record AvailabilityWindow(DayOfWeek day, LocalTimeRange hours) {

    public AvailabilityWindow {
        Objects.requireNonNull(day, "day");
        Objects.requireNonNull(hours, "hours");
    }
}

package dev.viren.maidbooking.schedule;

import dev.viren.maidbooking.common.time.TimeRange;
import java.util.Objects;

/** One visit holding a slot in a maid's schedule. */
public record Reservation(String occurrenceId, TimeRange range) {

    public Reservation {
        Objects.requireNonNull(occurrenceId, "occurrenceId");
        Objects.requireNonNull(range, "range");
    }
}

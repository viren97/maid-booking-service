package dev.viren.maidbooking.booking.handler;

import dev.viren.maidbooking.common.error.DomainException;
import java.time.Duration;

final class Durations {

    private Durations() {
    }

    static void requirePositive(Duration duration) {
        if (duration == null || duration.isZero() || duration.isNegative()) {
            throw DomainException.validation("duration must be positive");
        }
    }
}

package dev.viren.maidbooking.common.time;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class TimeRangeTest {

    private static final Instant NINE = Instant.parse("2026-12-07T03:30:00Z");   // 09:00 IST

    private static TimeRange hours(int fromOffset, int toOffset) {
        return new TimeRange(NINE.plus(Duration.ofHours(fromOffset)), NINE.plus(Duration.ofHours(toOffset)));
    }

    @Test
    void overlaps_touchingRanges_returnsFalse() {
        assertThat(hours(0, 1).overlaps(hours(1, 2))).isFalse();
        assertThat(hours(1, 2).overlaps(hours(0, 1))).isFalse();
    }

    @Test
    void overlaps_partialOverlap_returnsTrueBothWays() {
        assertThat(hours(0, 2).overlaps(hours(1, 3))).isTrue();
        assertThat(hours(1, 3).overlaps(hours(0, 2))).isTrue();
    }

    @Test
    void overlaps_oneInsideTheOther_returnsTrue() {
        assertThat(hours(0, 4).overlaps(hours(1, 2))).isTrue();
    }

    @Test
    void overlaps_identicalRanges_returnsTrue() {
        assertThat(hours(0, 1).overlaps(hours(0, 1))).isTrue();
    }

    @Test
    void of_startAndDuration_setsEnd() {
        TimeRange range = TimeRange.of(NINE, Duration.ofMinutes(90));

        assertThat(range.end()).isEqualTo(Instant.parse("2026-12-07T05:00:00Z"));
        assertThat(range.duration()).isEqualTo(Duration.ofMinutes(90));
    }

    @Test
    void constructor_endNotAfterStart_throws() {
        assertThatThrownBy(() -> new TimeRange(NINE, NINE)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> hours(2, 1)).isInstanceOf(IllegalArgumentException.class);
    }
}

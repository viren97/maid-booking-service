package dev.viren.maidbooking.common.time;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalTime;
import org.junit.jupiter.api.Test;

class LocalTimeRangeTest {

    private final LocalTimeRange morning = new LocalTimeRange(LocalTime.of(8, 0), LocalTime.of(14, 0));

    @Test
    void contains_exactlyTheWindow_returnsTrue() {
        assertThat(morning.contains(LocalTime.of(8, 0), LocalTime.of(14, 0))).isTrue();
    }

    @Test
    void contains_endsAfterWindow_returnsFalse() {
        assertThat(morning.contains(LocalTime.of(13, 0), LocalTime.of(14, 30))).isFalse();
    }

    @Test
    void contains_startsBeforeWindow_returnsFalse() {
        assertThat(morning.contains(LocalTime.of(7, 30), LocalTime.of(9, 0))).isFalse();
    }

    @Test
    void constructor_fromNotBeforeTo_throws() {
        assertThatThrownBy(() -> new LocalTimeRange(LocalTime.of(14, 0), LocalTime.of(8, 0)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}

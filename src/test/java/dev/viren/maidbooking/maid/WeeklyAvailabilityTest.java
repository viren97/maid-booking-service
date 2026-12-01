package dev.viren.maidbooking.maid;

import static dev.viren.maidbooking.support.TestData.IST;
import static dev.viren.maidbooking.support.TestData.MONDAY;
import static dev.viren.maidbooking.support.TestData.visit;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.viren.maidbooking.common.time.LocalTimeRange;
import dev.viren.maidbooking.common.time.TimeRange;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class WeeklyAvailabilityTest {

    private static AvailabilityWindow monday(String from, String to) {
        return new AvailabilityWindow(DayOfWeek.MONDAY, new LocalTimeRange(LocalTime.parse(from), LocalTime.parse(to)));
    }

    private final WeeklyAvailability mondayMornings = new WeeklyAvailability(List.of(monday("08:00", "14:00")));

    @Test
    void covers_visitInsideWindow_returnsTrue() {
        assertThat(mondayMornings.covers(visit(MONDAY, "09:00", "11:00"), IST)).isTrue();
    }

    @Test
    void covers_visitEndingAfterWindow_returnsFalse() {
        assertThat(mondayMornings.covers(visit(MONDAY, "13:00", "15:00"), IST)).isFalse();
    }

    @Test
    void covers_dayWithoutWindows_returnsFalse() {
        assertThat(mondayMornings.covers(visit(MONDAY.plusDays(1), "09:00", "10:00"), IST)).isFalse();
    }

    @Test
    void covers_visitCrossingMidnight_returnsFalse() {
        WeeklyAvailability allDay = new WeeklyAvailability(List.of(monday("00:00", "23:59")));
        TimeRange lateNight = new TimeRange(visit(MONDAY, "23:00", "23:30").start(),
                visit(MONDAY.plusDays(1), "00:30", "01:00").start());

        assertThat(allDay.covers(lateNight, IST)).isFalse();
    }

    @Test
    void constructor_touchingWindows_areMergedSoAVisitCanSpanBoth() {
        WeeklyAvailability split = new WeeklyAvailability(List.of(monday("10:00", "12:00"), monday("08:00", "10:00")));

        assertThat(split.covers(visit(MONDAY, "09:00", "11:00"), IST)).isTrue();
        assertThat(split.windows()).containsExactly(monday("08:00", "12:00"));
    }

    @Test
    void constructor_separateWindows_visitInTheGapIsNotCovered() {
        WeeklyAvailability split = new WeeklyAvailability(List.of(monday("08:00", "10:00"), monday("16:00", "18:00")));

        assertThat(split.covers(visit(MONDAY, "09:00", "11:00"), IST)).isFalse();
        assertThat(split.covers(visit(MONDAY, "16:30", "17:30"), IST)).isTrue();
    }

    @Test
    void constructor_noWindows_throws() {
        assertThatThrownBy(() -> new WeeklyAvailability(List.of())).isInstanceOf(IllegalArgumentException.class);
    }
}

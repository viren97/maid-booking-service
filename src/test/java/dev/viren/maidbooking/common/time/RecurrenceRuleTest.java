package dev.viren.maidbooking.common.time;

import static dev.viren.maidbooking.support.TestData.IST;
import static dev.viren.maidbooking.support.TestData.visit;
import static java.time.DayOfWeek.MONDAY;
import static java.time.DayOfWeek.SUNDAY;
import static java.time.DayOfWeek.WEDNESDAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RecurrenceRuleTest {

    private static final LocalDate DEC_7 = dev.viren.maidbooking.support.TestData.MONDAY;

    private static RecurrenceRule rule(Set<DayOfWeek> days, LocalDate from, LocalDate until) {
        return new RecurrenceRule(days, LocalTime.of(9, 0), Duration.ofHours(2), from, until);
    }

    @Test
    void expand_mondaysAndWednesdaysOverFourWeeks_givesEightVisitsInOrder() {
        var visits = rule(EnumSet.of(MONDAY, WEDNESDAY), DEC_7, LocalDate.of(2026, 12, 30)).expand(IST);

        assertThat(visits).hasSize(8);
        assertThat(visits.get(0)).isEqualTo(visit(DEC_7, "09:00", "11:00"));
        assertThat(visits.get(1)).isEqualTo(visit(LocalDate.of(2026, 12, 9), "09:00", "11:00"));
        assertThat(visits.get(7)).isEqualTo(visit(LocalDate.of(2026, 12, 30), "09:00", "11:00"));
    }

    @Test
    void expand_untilDateIsIncluded() {
        var visits = rule(EnumSet.of(MONDAY), DEC_7, DEC_7.plusWeeks(1)).expand(IST);

        assertThat(visits).containsExactly(visit(DEC_7, "09:00", "11:00"), visit(DEC_7.plusWeeks(1), "09:00", "11:00"));
    }

    @Test
    void expand_noMatchingDayInRange_throws() {
        RecurrenceRule sundaysInAWeekday = rule(EnumSet.of(SUNDAY), DEC_7, DEC_7.plusDays(5));

        assertThatThrownBy(() -> sundaysInAWeekday.expand(IST)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void constructor_untilBeforeFrom_throws() {
        assertThatThrownBy(() -> rule(EnumSet.of(MONDAY), DEC_7, DEC_7.minusDays(1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void constructor_spanLongerThanLimit_throws() {
        assertThatThrownBy(() -> rule(EnumSet.of(MONDAY), DEC_7, DEC_7.plusDays(RecurrenceRule.MAX_SPAN_DAYS + 1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("90 days");
    }

    @Test
    void constructor_noDays_throws() {
        assertThatThrownBy(() -> rule(Set.of(), DEC_7, DEC_7.plusDays(7))).isInstanceOf(IllegalArgumentException.class);
    }
}

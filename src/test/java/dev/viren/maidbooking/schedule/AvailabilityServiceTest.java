package dev.viren.maidbooking.schedule;

import static dev.viren.maidbooking.support.TestData.MONDAY;
import static dev.viren.maidbooking.support.TestData.maid;
import static dev.viren.maidbooking.support.TestData.visit;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.viren.maidbooking.common.error.SlotUnavailableException;
import dev.viren.maidbooking.common.time.TimeRange;
import dev.viren.maidbooking.config.AppProperties;
import dev.viren.maidbooking.maid.Maid;
import java.util.List;
import org.junit.jupiter.api.Test;

class AvailabilityServiceTest {

    private final InMemoryMaidScheduleRepository schedules = new InMemoryMaidScheduleRepository();
    private final AvailabilityService availability = new AvailabilityService(schedules, new AppProperties("Asia/Kolkata"));
    private final Maid asha = maid("asha");   // Mon–Sat 08:00–14:00

    @Test
    void isAvailable_insideHoursAndFree_returnsTrue() {
        assertThat(availability.isAvailable(asha, List.of(visit(MONDAY, "09:00", "11:00")))).isTrue();
    }

    @Test
    void isAvailable_outsideWorkingHours_returnsFalse() {
        assertThat(availability.isAvailable(asha, List.of(visit(MONDAY, "15:00", "16:00")))).isFalse();
    }

    @Test
    void isAvailable_alreadyBooked_returnsFalse() {
        availability.reserve(asha, List.of(new Reservation("o1", visit(MONDAY, "09:00", "11:00"))));

        assertThat(availability.isAvailable(asha, List.of(visit(MONDAY, "10:00", "11:00")))).isFalse();
    }

    @Test
    void reserve_oneVisitOnSunday_rejectsAllAndListsTheSundayVisit() {
        TimeRange sunday = visit(MONDAY.minusDays(1), "09:00", "10:00");

        assertThatThrownBy(() -> availability.reserve(asha, List.of(
                new Reservation("o1", visit(MONDAY, "09:00", "10:00")),
                new Reservation("o2", sunday))))
                .isInstanceOfSatisfying(SlotUnavailableException.class,
                        ex -> assertThat(ex.conflicts()).containsExactly(sunday));
        assertThat(schedules.forMaid("asha").reservations()).isEmpty();
    }

    @Test
    void release_makesTheSlotAvailableAgain() {
        Reservation booked = new Reservation("o1", visit(MONDAY, "09:00", "11:00"));
        availability.reserve(asha, List.of(booked));

        availability.release("asha", booked);

        assertThat(availability.isAvailable(asha, List.of(booked.range()))).isTrue();
    }
}

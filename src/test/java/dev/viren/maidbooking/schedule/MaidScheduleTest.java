package dev.viren.maidbooking.schedule;

import static dev.viren.maidbooking.support.TestData.MONDAY;
import static dev.viren.maidbooking.support.TestData.visit;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.viren.maidbooking.common.error.SlotUnavailableException;
import dev.viren.maidbooking.common.time.TimeRange;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class MaidScheduleTest {

    private final MaidSchedule schedule = new MaidSchedule("maid-1");

    private static Reservation reservation(String id, TimeRange range) {
        return new Reservation(id, range);
    }

    @Test
    void reserveAll_freeSlots_reservesEveryVisit() {
        schedule.reserveAll(List.of(
                reservation("o1", visit(MONDAY, "09:00", "11:00")),
                reservation("o2", visit(MONDAY.plusDays(2), "09:00", "11:00"))));

        assertThat(schedule.reservations()).extracting(Reservation::occurrenceId).containsExactly("o1", "o2");
    }

    @Test
    void reserveAll_touchingAnExistingVisit_isAllowed() {
        schedule.reserveAll(List.of(reservation("o1", visit(MONDAY, "09:00", "10:00"))));

        schedule.reserveAll(List.of(reservation("o2", visit(MONDAY, "10:00", "11:00"))));

        assertThat(schedule.reservations()).hasSize(2);
    }

    @Test
    void reserveAll_overlapsVisitStartingEarlier_throwsWithThatRange() {
        schedule.reserveAll(List.of(reservation("o1", visit(MONDAY, "09:00", "11:00"))));
        TimeRange clashing = visit(MONDAY, "10:00", "12:00");

        assertThatThrownBy(() -> schedule.reserveAll(List.of(reservation("o2", clashing))))
                .isInstanceOfSatisfying(SlotUnavailableException.class,
                        ex -> assertThat(ex.conflicts()).containsExactly(clashing));
    }

    @Test
    void reserveAll_spansSeveralLaterVisits_isDetectedThroughTheNextVisit() {
        schedule.reserveAll(List.of(
                reservation("o1", visit(MONDAY, "10:00", "11:00")),
                reservation("o2", visit(MONDAY, "12:00", "13:00"))));

        assertThatThrownBy(() -> schedule.reserveAll(List.of(reservation("o3", visit(MONDAY, "08:00", "14:00")))))
                .isInstanceOf(SlotUnavailableException.class);
    }

    @Test
    void reserveAll_oneOfManyClashes_reservesNothingAndListsOnlyTheClash() {
        schedule.reserveAll(List.of(reservation("existing", visit(MONDAY.plusDays(2), "10:00", "11:00"))));
        TimeRange clash = visit(MONDAY.plusDays(2), "09:00", "11:00");

        assertThatThrownBy(() -> schedule.reserveAll(List.of(
                reservation("a", visit(MONDAY, "09:00", "11:00")),
                reservation("b", clash),
                reservation("c", visit(MONDAY.plusDays(7), "09:00", "11:00")))))
                .isInstanceOfSatisfying(SlotUnavailableException.class,
                        ex -> assertThat(ex.conflicts()).containsExactly(clash));
        assertThat(schedule.reservations()).extracting(Reservation::occurrenceId).containsExactly("existing");
    }

    @Test
    void reserveAll_requestedVisitsOverlapEachOther_throws() {
        assertThatThrownBy(() -> schedule.reserveAll(List.of(
                reservation("a", visit(MONDAY, "09:00", "11:00")),
                reservation("b", visit(MONDAY, "10:00", "12:00")))))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void release_freesTheSlotForANewBooking() {
        Reservation booked = reservation("o1", visit(MONDAY, "09:00", "11:00"));
        schedule.reserveAll(List.of(booked));

        schedule.release(booked);
        schedule.reserveAll(List.of(reservation("o2", visit(MONDAY, "09:00", "11:00"))));

        assertThat(schedule.reservations()).extracting(Reservation::occurrenceId).containsExactly("o2");
    }

    @Test
    void release_slotHeldByAnotherVisit_leavesItAlone() {
        schedule.reserveAll(List.of(reservation("o1", visit(MONDAY, "09:00", "11:00"))));

        schedule.release(reservation("someone-else", visit(MONDAY, "09:00", "11:00")));

        assertThat(schedule.reservations()).extracting(Reservation::occurrenceId).containsExactly("o1");
    }

    @Test
    void reserveAll_fiftyConcurrentRequestsForSameSlot_exactlyOneSucceeds() throws Exception {
        int threads = 50;
        AtomicInteger successes = new AtomicInteger();
        AtomicInteger rejections = new AtomicInteger();
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                String occurrenceId = "o" + i;
                futures.add(pool.submit(() -> {
                    start.await();
                    try {
                        schedule.reserveAll(List.of(reservation(occurrenceId, visit(MONDAY, "09:00", "11:00"))));
                        successes.incrementAndGet();
                    } catch (SlotUnavailableException expected) {
                        rejections.incrementAndGet();
                    }
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> future : futures) {
                future.get();
            }
        } finally {
            pool.shutdownNow();
        }

        assertThat(successes.get()).isEqualTo(1);
        assertThat(rejections.get()).isEqualTo(threads - 1);
        assertThat(schedule.reservations()).hasSize(1);
    }
}

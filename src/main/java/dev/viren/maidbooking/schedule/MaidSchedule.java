package dev.viren.maidbooking.schedule;

import dev.viren.maidbooking.common.error.SlotUnavailableException;
import dev.viren.maidbooking.common.time.TimeRange;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * The visits one maid is booked for, and the single place that decides whether a new visit fits.
 *
 * <p><b>Data structure:</b> a {@code TreeMap} keyed by visit start. Booked visits never overlap, so a new visit can
 * only clash with the visit starting at or just before it ({@code floorEntry}) or the first one after it
 * ({@code higherEntry}): two O(log n) lookups instead of a scan. Alternatives: a plain list scanned in O(n) (simplest);
 * an interval tree (needed only if a maid could take overlapping jobs); a {@code BitSet} of fixed 30-minute slots per
 * day (fast, but forces a slot size); in a database, an exclusion constraint on (maid, time range).
 *
 * <p><b>Concurrency:</b> each schedule has its own lock, so the check and the reservation happen in one step and two
 * customers can never both get the same slot. A booking only ever involves one maid, so one lock suffices and there
 * is no deadlock risk.
 */
public final class MaidSchedule {

    private final String maidId;
    private final TreeMap<Instant, Reservation> byStart = new TreeMap<>();
    private final ReentrantLock lock = new ReentrantLock();

    public MaidSchedule(String maidId) {
        this.maidId = maidId;
    }

    /**
     * Reserves every visit or none. Throws {@link SlotUnavailableException} listing each requested visit that
     * clashes with an existing one.
     */
    public void reserveAll(List<Reservation> reservations) {
        requireNoOverlapAmong(reservations);
        locked(() -> {
            List<TimeRange> conflicts = reservations.stream()
                    .map(Reservation::range)
                    .filter(this::clashes)
                    .toList();
            if (!conflicts.isEmpty()) {
                throw new SlotUnavailableException(maidId, conflicts);
            }
            reservations.forEach(reservation -> byStart.put(reservation.range().start(), reservation));
            return null;
        });
    }

    /** Frees the slot held by this visit. Does nothing if the slot is no longer held by it. */
    public void release(Reservation reservation) {
        locked(() -> byStart.remove(reservation.range().start(), reservation));
    }

    /** The requested ranges that clash with booked visits. */
    public List<TimeRange> conflicts(List<TimeRange> ranges) {
        return locked(() -> ranges.stream().filter(this::clashes).toList());
    }

    public List<Reservation> reservations() {
        return locked(() -> List.copyOf(byStart.values()));
    }

    private boolean clashes(TimeRange range) {
        Map.Entry<Instant, Reservation> before = byStart.floorEntry(range.start());
        Map.Entry<Instant, Reservation> after = byStart.higherEntry(range.start());
        return (before != null && before.getValue().range().overlaps(range))
                || (after != null && after.getValue().range().overlaps(range));
    }

    private static void requireNoOverlapAmong(List<Reservation> reservations) {
        List<TimeRange> sorted = new ArrayList<>(reservations.stream().map(Reservation::range).toList());
        sorted.sort(Comparator.naturalOrder());
        for (int i = 1; i < sorted.size(); i++) {
            if (sorted.get(i - 1).overlaps(sorted.get(i))) {
                throw new IllegalArgumentException("requested visits overlap each other: " + sorted.get(i));
            }
        }
    }

    private <T> T locked(Supplier<T> action) {
        lock.lock();
        try {
            return action.get();
        } finally {
            lock.unlock();
        }
    }
}

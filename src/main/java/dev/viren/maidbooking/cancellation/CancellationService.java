package dev.viren.maidbooking.cancellation;

import dev.viren.maidbooking.booking.Booking;
import dev.viren.maidbooking.booking.BookingService;
import dev.viren.maidbooking.booking.Occurrence;
import dev.viren.maidbooking.booking.OccurrenceStatus;
import dev.viren.maidbooking.common.error.DomainException;
import dev.viren.maidbooking.common.error.ErrorCode;
import dev.viren.maidbooking.common.lock.StripedLockManager;
import dev.viren.maidbooking.payment.Refund;
import dev.viren.maidbooking.payment.RefundService;
import dev.viren.maidbooking.schedule.AvailabilityService;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Cancels one visit or the rest of a series. For each visit: move it to CANCELLED (state machine), free its slot in
 * the maid's schedule, and refund it by the refund policy if it was paid.
 *
 * <p>Runs under the booking's lock, the same one payments take, so a payment and a cancellation on one booking can
 * never interleave. Locks are always taken booking first, then maid (inside {@code release}); nothing takes them the
 * other way round, so there is no deadlock.
 */
@Service
public class CancellationService {

    private final BookingService bookingService;
    private final AvailabilityService availability;
    private final RefundService refundService;
    private final StripedLockManager bookingLocks;
    private final Clock clock;

    public CancellationService(BookingService bookingService, AvailabilityService availability,
                               RefundService refundService, StripedLockManager bookingLocks, Clock clock) {
        this.bookingService = bookingService;
        this.availability = availability;
        this.refundService = refundService;
        this.bookingLocks = bookingLocks;
        this.clock = clock;
    }

    public CancellationResult cancelOccurrence(String bookingId, String occurrenceId) {
        return bookingLocks.withLock(bookingId, () -> {
            Booking booking = bookingService.get(bookingId);
            Occurrence visit = booking.occurrence(occurrenceId);
            if (hasStarted(visit)) {
                throw new DomainException(ErrorCode.CANCELLATION_NOT_ALLOWED,
                        "Visit " + occurrenceId + " has already started");
            }
            return cancel(booking, List.of(visit));
        });
    }

    /** Cancels every visit that hasn't started and isn't already cancelled; past visits are left as they are. */
    public CancellationResult cancelSeries(String bookingId) {
        return bookingLocks.withLock(bookingId, () -> {
            Booking booking = bookingService.get(bookingId);
            List<Occurrence> upcoming = booking.occurrences().stream()
                    .filter(visit -> visit.status() != OccurrenceStatus.CANCELLED)
                    .filter(visit -> !hasStarted(visit))
                    .toList();
            if (upcoming.isEmpty()) {
                throw new DomainException(ErrorCode.ILLEGAL_STATE_TRANSITION,
                        "Booking " + bookingId + " has no upcoming visits to cancel");
            }
            return cancel(booking, upcoming);
        });
    }

    private CancellationResult cancel(Booking booking, List<Occurrence> visits) {
        List<Refund> refunds = new ArrayList<>();
        for (Occurrence visit : visits) {
            boolean paid = visit.status() == OccurrenceStatus.CONFIRMED;
            visit.cancel();
            availability.release(booking.maidId(), visit.toReservation());
            if (paid) {
                refunds.add(refundService.refund(visit));
            }
        }
        return new CancellationResult(booking, visits.stream().map(Occurrence::id).toList(), refunds);
    }

    private boolean hasStarted(Occurrence visit) {
        return !visit.range().start().isAfter(clock.instant());
    }
}

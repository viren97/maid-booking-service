package dev.viren.maidbooking.booking;

import dev.viren.maidbooking.common.error.DomainException;
import dev.viren.maidbooking.common.error.ErrorCode;

/**
 * State pattern for a visit's lifecycle:
 *
 * <pre>
 *   PENDING_PAYMENT ──confirm (payment succeeded)──▶ CONFIRMED
 *          │                                             │
 *          └──cancel──▶ CANCELLED ◀──cancel (+ refund)───┘
 * </pre>
 *
 * Each state overrides only the transitions it allows; everything else is rejected with
 * {@code ILLEGAL_STATE_TRANSITION}. The visit never sets its status directly. Adding a state is one new subclass and
 * one line in {@link #of}; the {@code switch} fails to compile until it is added.
 *
 * <p>Alternative: one enum whose constants carry the behaviour. Shorter, but it mixes data with behaviour and differs
 * from the sealed-class design used in wallet-ledger.
 */
public abstract sealed class OccurrenceState
        permits OccurrenceState.Pending, OccurrenceState.Confirmed, OccurrenceState.Cancelled {

    private static final Pending PENDING = new Pending();
    private static final Confirmed CONFIRMED = new Confirmed();
    private static final Cancelled CANCELLED = new Cancelled();

    private final OccurrenceStatus status;

    private OccurrenceState(OccurrenceStatus status) {
        this.status = status;
    }

    public static OccurrenceState of(OccurrenceStatus status) {
        return switch (status) {
            case PENDING_PAYMENT -> PENDING;
            case CONFIRMED -> CONFIRMED;
            case CANCELLED -> CANCELLED;
        };
    }

    void confirm(Occurrence occurrence, String paymentId) {
        throw reject(occurrence, OccurrenceStatus.CONFIRMED);
    }

    void cancel(Occurrence occurrence) {
        throw reject(occurrence, OccurrenceStatus.CANCELLED);
    }

    private DomainException reject(Occurrence occurrence, OccurrenceStatus target) {
        return new DomainException(ErrorCode.ILLEGAL_STATE_TRANSITION,
                "Visit " + occurrence.id() + " cannot move from " + status + " to " + target);
    }

    static final class Pending extends OccurrenceState {
        private Pending() {
            super(OccurrenceStatus.PENDING_PAYMENT);
        }

        @Override
        void confirm(Occurrence occurrence, String paymentId) {
            occurrence.markConfirmed(paymentId);
        }

        @Override
        void cancel(Occurrence occurrence) {
            occurrence.markCancelled();
        }
    }

    static final class Confirmed extends OccurrenceState {
        private Confirmed() {
            super(OccurrenceStatus.CONFIRMED);
        }

        @Override
        void cancel(Occurrence occurrence) {
            occurrence.markCancelled();
        }
    }

    static final class Cancelled extends OccurrenceState {
        private Cancelled() {
            super(OccurrenceStatus.CANCELLED);
        }
    }
}

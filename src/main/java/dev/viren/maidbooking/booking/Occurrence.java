package dev.viren.maidbooking.booking;

import dev.viren.maidbooking.common.money.Money;
import dev.viren.maidbooking.common.time.TimeRange;
import dev.viren.maidbooking.schedule.Reservation;
import java.util.Objects;
import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;

/**
 * One dated visit of a booking. Status changes go through {@link OccurrenceState}; callers hold the booking's lock
 * while changing it. The fields are {@code volatile} so a read without the lock (GET) always sees the latest value.
 * Getters only: there are no setters, so nothing can change the status except the state machine.
 */
@Getter
@RequiredArgsConstructor
public final class Occurrence {

    private final @NonNull String id;
    private final @NonNull String bookingId;
    private final @NonNull TimeRange range;
    private final @NonNull Money price;
    private volatile OccurrenceStatus status = OccurrenceStatus.PENDING_PAYMENT;
    private volatile String paymentId;

    public void confirm(String paymentId) {
        OccurrenceState.of(status).confirm(this, Objects.requireNonNull(paymentId, "paymentId"));
    }

    public void cancel() {
        OccurrenceState.of(status).cancel(this);
    }

    void markConfirmed(String paymentId) {
        this.paymentId = paymentId;
        this.status = OccurrenceStatus.CONFIRMED;
    }

    void markCancelled() {
        this.status = OccurrenceStatus.CANCELLED;
    }

    public Reservation toReservation() {
        return new Reservation(id, range);
    }

    public boolean isPaid() {
        return paymentId != null;
    }
}

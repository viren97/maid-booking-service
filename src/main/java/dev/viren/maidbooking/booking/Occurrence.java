package dev.viren.maidbooking.booking;

import dev.viren.maidbooking.common.money.Money;
import dev.viren.maidbooking.common.time.TimeRange;
import dev.viren.maidbooking.schedule.Reservation;
import java.util.Objects;

/**
 * One dated visit of a booking. Status changes go through {@link OccurrenceState}; callers hold the booking's lock
 * while changing it. The fields are {@code volatile} so a read without the lock (GET) always sees the latest value.
 */
public final class Occurrence {

    private final String id;
    private final String bookingId;
    private final TimeRange range;
    private final Money price;
    private volatile OccurrenceStatus status = OccurrenceStatus.PENDING_PAYMENT;
    private volatile String paymentId;

    public Occurrence(String id, String bookingId, TimeRange range, Money price) {
        this.id = Objects.requireNonNull(id, "id");
        this.bookingId = Objects.requireNonNull(bookingId, "bookingId");
        this.range = Objects.requireNonNull(range, "range");
        this.price = Objects.requireNonNull(price, "price");
    }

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

    public String id() {
        return id;
    }

    public String bookingId() {
        return bookingId;
    }

    public TimeRange range() {
        return range;
    }

    public Money price() {
        return price;
    }

    public OccurrenceStatus status() {
        return status;
    }

    public String paymentId() {
        return paymentId;
    }
}

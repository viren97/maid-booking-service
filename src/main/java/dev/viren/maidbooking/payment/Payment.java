package dev.viren.maidbooking.payment;

import dev.viren.maidbooking.common.money.Money;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/** One charge attempt for one or more visits of a booking. A declined attempt is recorded too, as FAILED. */
public record Payment(
        String id,
        String bookingId,
        List<String> occurrenceIds,
        Money amount,
        PaymentMethod method,
        PaymentStatus status,
        String gatewayReference,
        String failureReason,
        Instant createdAt) {

    public Payment {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(bookingId, "bookingId");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(method, "method");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
        occurrenceIds = List.copyOf(occurrenceIds);
    }

    public boolean succeeded() {
        return status == PaymentStatus.SUCCEEDED;
    }
}

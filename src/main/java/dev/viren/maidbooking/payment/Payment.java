package dev.viren.maidbooking.payment;

import dev.viren.maidbooking.common.money.Money;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * One charge attempt for one or more visits of a booking. Created as INITIATED and saved before the gateway is
 * called; the gateway's answer then moves it to SUCCEEDED or FAILED through {@link PaymentState}. The changing fields
 * are {@code volatile} so a GET without the booking lock always sees the latest value.
 */
public final class Payment {

    private final String id;
    private final String bookingId;
    private final List<String> occurrenceIds;
    private final Money amount;
    private final PaymentMethod method;
    private final Instant createdAt;
    private volatile PaymentStatus status = PaymentStatus.INITIATED;
    private volatile String gatewayReference;
    private volatile String failureReason;

    private Payment(String id, String bookingId, List<String> occurrenceIds, Money amount, PaymentMethod method,
                    Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.bookingId = Objects.requireNonNull(bookingId, "bookingId");
        this.occurrenceIds = List.copyOf(occurrenceIds);
        this.amount = Objects.requireNonNull(amount, "amount");
        this.method = Objects.requireNonNull(method, "method");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public static Payment initiate(String id, String bookingId, List<String> occurrenceIds, Money amount,
                                   PaymentMethod method, Instant createdAt) {
        return new Payment(id, bookingId, occurrenceIds, amount, method, createdAt);
    }

    public void succeed(String gatewayReference) {
        PaymentState.of(status).succeed(this, gatewayReference);
    }

    public void fail(String gatewayReference, String reason) {
        PaymentState.of(status).fail(this, gatewayReference, reason);
    }

    void markSucceeded(String gatewayReference) {
        this.gatewayReference = gatewayReference;
        this.status = PaymentStatus.SUCCEEDED;
    }

    void markFailed(String gatewayReference, String reason) {
        this.gatewayReference = gatewayReference;
        this.failureReason = reason;
        this.status = PaymentStatus.FAILED;
    }

    public boolean succeeded() {
        return status == PaymentStatus.SUCCEEDED;
    }

    public String id() {
        return id;
    }

    public String bookingId() {
        return bookingId;
    }

    public List<String> occurrenceIds() {
        return occurrenceIds;
    }

    public Money amount() {
        return amount;
    }

    public PaymentMethod method() {
        return method;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public PaymentStatus status() {
        return status;
    }

    public String gatewayReference() {
        return gatewayReference;
    }

    public String failureReason() {
        return failureReason;
    }
}

package dev.viren.maidbooking.payment;

import java.util.Objects;

/**
 * Something sent to the payment gateway: a {@link Payment} (charge) or a {@link Refund}. Holds the shared lifecycle
 * (status, gateway reference, failure reason) once, and moves it only through {@link PaymentState}.
 *
 * <p>Package-private, and so are the {@code mark…} methods: code outside this package can only call
 * {@link #succeed}/{@link #fail}, which go through the state machine. The changing fields are {@code volatile} so a
 * read without a lock (GET) always sees the latest value.
 */
abstract class GatewayTransaction {

    private final String id;
    private volatile PaymentStatus status = PaymentStatus.INITIATED;
    private volatile String gatewayReference;
    private volatile String failureReason;

    GatewayTransaction(String id) {
        this.id = Objects.requireNonNull(id, "id");
    }

    /** "Payment" or "Refund", for error messages. */
    abstract String kind();

    public final void succeed(String gatewayReference) {
        PaymentState.of(status).succeed(this, gatewayReference);
    }

    public final void fail(String gatewayReference, String reason) {
        PaymentState.of(status).fail(this, gatewayReference, reason);
    }

    final void markSucceeded(String gatewayReference) {
        this.gatewayReference = gatewayReference;
        this.status = PaymentStatus.SUCCEEDED;
    }

    final void markFailed(String gatewayReference, String reason) {
        this.gatewayReference = gatewayReference;
        this.failureReason = reason;
        this.status = PaymentStatus.FAILED;
    }

    final String describe() {
        return kind() + " " + id;
    }

    public final String id() {
        return id;
    }

    public final PaymentStatus status() {
        return status;
    }

    public final boolean succeeded() {
        return status == PaymentStatus.SUCCEEDED;
    }

    public final String gatewayReference() {
        return gatewayReference;
    }

    public final String failureReason() {
        return failureReason;
    }
}

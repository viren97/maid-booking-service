package dev.viren.maidbooking.payment;

import dev.viren.maidbooking.common.error.DomainException;
import dev.viren.maidbooking.common.error.ErrorCode;

/**
 * State pattern for a payment, same shape as {@code OccurrenceState}:
 *
 * <pre>
 *   INITIATED ──gateway approved──▶ SUCCEEDED
 *       └──────gateway declined──▶ FAILED
 * </pre>
 *
 * The payment is saved as INITIATED <i>before</i> the gateway is called, so an attempt is never lost. If the gateway
 * gives no answer it stays INITIATED (outcome unknown) rather than being assumed failed.
 */
public abstract sealed class PaymentState
        permits PaymentState.Initiated, PaymentState.Succeeded, PaymentState.Failed {

    private static final Initiated INITIATED = new Initiated();
    private static final Succeeded SUCCEEDED = new Succeeded();
    private static final Failed FAILED = new Failed();

    private final PaymentStatus status;

    private PaymentState(PaymentStatus status) {
        this.status = status;
    }

    public static PaymentState of(PaymentStatus status) {
        return switch (status) {
            case INITIATED -> INITIATED;
            case SUCCEEDED -> SUCCEEDED;
            case FAILED -> FAILED;
        };
    }

    void succeed(Payment payment, String gatewayReference) {
        throw reject(payment, PaymentStatus.SUCCEEDED);
    }

    void fail(Payment payment, String gatewayReference, String reason) {
        throw reject(payment, PaymentStatus.FAILED);
    }

    private DomainException reject(Payment payment, PaymentStatus target) {
        return new DomainException(ErrorCode.ILLEGAL_STATE_TRANSITION,
                "Payment " + payment.id() + " cannot move from " + status + " to " + target);
    }

    static final class Initiated extends PaymentState {
        private Initiated() {
            super(PaymentStatus.INITIATED);
        }

        @Override
        void succeed(Payment payment, String gatewayReference) {
            payment.markSucceeded(gatewayReference);
        }

        @Override
        void fail(Payment payment, String gatewayReference, String reason) {
            payment.markFailed(gatewayReference, reason);
        }
    }

    static final class Succeeded extends PaymentState {
        private Succeeded() {
            super(PaymentStatus.SUCCEEDED);
        }
    }

    static final class Failed extends PaymentState {
        private Failed() {
            super(PaymentStatus.FAILED);
        }
    }
}

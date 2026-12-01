package dev.viren.maidbooking.payment;

/** Final as soon as the payment is recorded: payments are synchronous, so there is no in-between state. */
public enum PaymentStatus {
    SUCCEEDED,
    FAILED
}

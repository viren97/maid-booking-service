package dev.viren.maidbooking.payment;

/** Transitions live in {@link PaymentState}. */
public enum PaymentStatus {
    /** Saved before the gateway is called; stays here if the gateway gave no answer (outcome unknown). */
    INITIATED,
    SUCCEEDED,
    FAILED
}

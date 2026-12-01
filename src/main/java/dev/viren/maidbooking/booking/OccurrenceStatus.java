package dev.viren.maidbooking.booking;

/** The lifecycle of one visit. Transitions live in {@link OccurrenceState}. */
public enum OccurrenceStatus {
    PENDING_PAYMENT,
    CONFIRMED,
    CANCELLED
}

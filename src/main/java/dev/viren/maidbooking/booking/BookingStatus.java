package dev.viren.maidbooking.booking;

/** Always worked out from the visits ({@link Booking#status()}), never stored, so it can't disagree with them. */
public enum BookingStatus {
    PENDING_PAYMENT,
    CONFIRMED,
    CANCELLED
}

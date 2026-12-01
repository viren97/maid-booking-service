package dev.viren.maidbooking.booking;

public enum BookingType {
    /** One visit starting now. */
    INSTANT,
    /** One visit at a chosen future time. */
    SCHEDULED,
    /** One visit per matching date of a repeating slot. */
    RECURRING
}

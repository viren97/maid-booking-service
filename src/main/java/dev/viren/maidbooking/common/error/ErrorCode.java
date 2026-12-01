package dev.viren.maidbooking.common.error;

/** Stable, machine-readable error codes returned in the {@code code} field of every error response. */
public enum ErrorCode {
    VALIDATION_FAILED("Validation failed"),
    NOT_FOUND("Not found"),
    SLOT_UNAVAILABLE("Slot unavailable"),
    ILLEGAL_STATE_TRANSITION("Illegal state transition"),
    CANCELLATION_NOT_ALLOWED("Cancellation not allowed"),
    REQUEST_IN_PROGRESS("Request in progress"),
    IDEMPOTENCY_KEY_REUSED("Idempotency key reused"),
    GATEWAY_ERROR("Payment gateway error");

    private final String title;

    ErrorCode(String title) {
        this.title = title;
    }

    public String title() {
        return title;
    }
}

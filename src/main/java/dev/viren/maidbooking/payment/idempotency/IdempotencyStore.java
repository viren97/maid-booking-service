package dev.viren.maidbooking.payment.idempotency;

/**
 * Remembers which payment each {@code Idempotency-Key} produced, so a retried request is answered with the original
 * payment instead of charging again.
 */
public interface IdempotencyStore {

    /**
     * Claims the key for a request with this fingerprint.
     *
     * @return {@link Claim.New} if the caller should process the request, or {@link Claim.Completed} with the payment
     *     to replay
     * @throws dev.viren.maidbooking.common.error.DomainException {@code REQUEST_IN_PROGRESS} if the first request is
     *     still running; {@code IDEMPOTENCY_KEY_REUSED} if the key was used for a different request
     */
    Claim claim(String key, String fingerprint);

    /** Records the payment the claimed key produced. */
    void complete(String key, String paymentId);

    /** Gives the key back after the request failed with an error, so the client can retry with it. */
    void release(String key);

    sealed interface Claim {
        record New() implements Claim {
        }

        record Completed(String paymentId) implements Claim {
        }
    }
}

package dev.viren.maidbooking.payment.idempotency;

import dev.viren.maidbooking.common.error.DomainException;
import dev.viren.maidbooking.common.error.ErrorCode;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * {@code putIfAbsent} makes the claim atomic: of two identical requests arriving together, exactly one gets
 * {@link Claim.New}. The gateway is never called inside a map operation (a slow call inside {@code computeIfAbsent}
 * would block that part of the map). Same approach as wallet-ledger's {@code Idempotency-Key} handling.
 *
 * <p>Keys are kept for the life of the process. Alternatives: Redis {@code SET NX} with a TTL, or a unique column in
 * the database.
 */
@Component
public class InMemoryIdempotencyStore implements IdempotencyStore {

    private record Entry(String fingerprint, String paymentId) {
    }

    private final Map<String, Entry> entries = new ConcurrentHashMap<>();

    @Override
    public Claim claim(String key, String fingerprint) {
        Entry existing = entries.putIfAbsent(key, new Entry(fingerprint, null));
        if (existing == null) {
            return new Claim.New();
        }
        if (!existing.fingerprint().equals(fingerprint)) {
            throw new DomainException(ErrorCode.IDEMPOTENCY_KEY_REUSED,
                    "Idempotency-Key " + key + " was already used for a different request");
        }
        if (existing.paymentId() == null) {
            throw new DomainException(ErrorCode.REQUEST_IN_PROGRESS,
                    "A request with Idempotency-Key " + key + " is still being processed");
        }
        return new Claim.Completed(existing.paymentId());
    }

    @Override
    public void complete(String key, String paymentId) {
        entries.computeIfPresent(key, (k, entry) -> new Entry(entry.fingerprint(), paymentId));
    }

    @Override
    public void release(String key) {
        entries.computeIfPresent(key, (k, entry) -> entry.paymentId() == null ? null : entry);
    }
}

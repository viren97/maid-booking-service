package dev.viren.maidbooking.payment;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.TreeSet;

/**
 * A request to pay for visits of a booking. {@code occurrenceIds} empty means "every visit still awaiting payment".
 */
public record PayCommand(String bookingId, String idempotencyKey, List<String> occurrenceIds, PaymentInstrument instrument) {

    public PayCommand {
        Objects.requireNonNull(bookingId, "bookingId");
        Objects.requireNonNull(instrument, "instrument");
        if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 255) {
            throw new IllegalArgumentException("Idempotency-Key must be 1–255 characters");
        }
        occurrenceIds = occurrenceIds == null ? List.of() : List.copyOf(new TreeSet<>(occurrenceIds));
    }

    /**
     * Identifies the request behind an idempotency key: same booking, visits and instrument → same fingerprint.
     * Hashed, so payment details are not kept alongside the key.
     */
    public String fingerprint() {
        String canonical = bookingId + "|" + occurrenceIds + "|" + instrument;
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is always available", e);
        }
    }
}

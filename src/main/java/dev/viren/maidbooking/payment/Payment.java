package dev.viren.maidbooking.payment;

import dev.viren.maidbooking.common.money.Money;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * One charge attempt for one or more visits of a booking. Created as INITIATED and saved before the gateway is
 * called; the gateway's answer then moves it to SUCCEEDED or FAILED (lifecycle in {@link GatewayTransaction}).
 */
public final class Payment extends GatewayTransaction {

    private final String bookingId;
    private final List<String> occurrenceIds;
    private final Money amount;
    private final PaymentMethod method;
    private final Instant createdAt;

    private Payment(String id, String bookingId, List<String> occurrenceIds, Money amount, PaymentMethod method,
                    Instant createdAt) {
        super(id);
        this.bookingId = Objects.requireNonNull(bookingId, "bookingId");
        this.occurrenceIds = List.copyOf(occurrenceIds);
        this.amount = Objects.requireNonNull(amount, "amount");
        this.method = Objects.requireNonNull(method, "method");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public static Payment initiate(String id, String bookingId, List<String> occurrenceIds, Money amount,
                                   PaymentMethod method, Instant createdAt) {
        return new Payment(id, bookingId, occurrenceIds, amount, method, createdAt);
    }

    @Override
    String kind() {
        return "Payment";
    }

    public String bookingId() {
        return bookingId;
    }

    public List<String> occurrenceIds() {
        return occurrenceIds;
    }

    public Money amount() {
        return amount;
    }

    public PaymentMethod method() {
        return method;
    }

    public Instant createdAt() {
        return createdAt;
    }
}

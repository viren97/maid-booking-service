package dev.viren.maidbooking.payment;

import dev.viren.maidbooking.common.money.Money;
import java.time.Instant;
import java.util.Objects;

/**
 * Money returned for one cancelled, paid visit. Same lifecycle as a payment: saved as INITIATED before the gateway is
 * called, then SUCCEEDED or FAILED; it stays INITIATED if the gateway gives no answer.
 */
public final class Refund extends GatewayTransaction {

    private final String paymentId;
    private final String occurrenceId;
    private final Money amount;
    private final Instant createdAt;

    private Refund(String id, String paymentId, String occurrenceId, Money amount, Instant createdAt) {
        super(id);
        this.paymentId = Objects.requireNonNull(paymentId, "paymentId");
        this.occurrenceId = Objects.requireNonNull(occurrenceId, "occurrenceId");
        this.amount = Objects.requireNonNull(amount, "amount");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public static Refund initiate(String id, String paymentId, String occurrenceId, Money amount, Instant createdAt) {
        return new Refund(id, paymentId, occurrenceId, amount, createdAt);
    }

    @Override
    String kind() {
        return "Refund";
    }

    public String paymentId() {
        return paymentId;
    }

    public String occurrenceId() {
        return occurrenceId;
    }

    public Money amount() {
        return amount;
    }

    public Instant createdAt() {
        return createdAt;
    }
}

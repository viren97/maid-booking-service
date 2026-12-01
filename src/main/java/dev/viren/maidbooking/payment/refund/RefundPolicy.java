package dev.viren.maidbooking.payment.refund;

import dev.viren.maidbooking.common.money.Money;
import java.time.Duration;

/** How much of a paid visit's price comes back when it is cancelled. One active implementation; swap to change the rules. */
public interface RefundPolicy {

    /** @param noticeGiven time between the cancellation and the visit's start (positive: the visit hasn't started) */
    Money refundFor(Money paid, Duration noticeGiven);
}

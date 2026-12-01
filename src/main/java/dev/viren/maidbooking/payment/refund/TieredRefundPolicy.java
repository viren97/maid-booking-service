package dev.viren.maidbooking.payment.refund;

import dev.viren.maidbooking.common.money.Money;
import java.time.Duration;
import org.springframework.stereotype.Component;

/** 24 hours' notice or more: 100%. 2 to 24 hours: 50%. Under 2 hours: nothing. */
@Component
public class TieredRefundPolicy implements RefundPolicy {

    static final Duration FULL_REFUND_NOTICE = Duration.ofHours(24);
    static final Duration HALF_REFUND_NOTICE = Duration.ofHours(2);

    @Override
    public Money refundFor(Money paid, Duration noticeGiven) {
        if (noticeGiven.compareTo(FULL_REFUND_NOTICE) >= 0) {
            return paid;
        }
        if (noticeGiven.compareTo(HALF_REFUND_NOTICE) >= 0) {
            return paid.percent(50);
        }
        return Money.ZERO;
    }
}

package dev.viren.maidbooking.payment.refund;

import static org.assertj.core.api.Assertions.assertThat;

import dev.viren.maidbooking.common.money.Money;
import java.time.Duration;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TieredRefundPolicyTest {

    private final TieredRefundPolicy policy = new TieredRefundPolicy();

    @ParameterizedTest(name = "{0} minutes' notice refunds {1}")
    @CsvSource({
            "2880, 600.00",   // 48h
            "1440, 600.00",   // exactly 24h: full
            "1439, 300.00",   // just under 24h: half
            "120,  300.00",   // exactly 2h: half
            "119,  0.00",     // just under 2h: nothing
            "1,    0.00"})
    void refundFor_byNoticeGiven(long minutes, String expected) {
        assertThat(policy.refundFor(Money.ofRupees("600.00"), Duration.ofMinutes(minutes)))
                .isEqualTo(Money.ofRupees(expected));
    }
}

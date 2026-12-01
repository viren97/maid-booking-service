package dev.viren.maidbooking.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.viren.maidbooking.common.error.DomainException;
import dev.viren.maidbooking.common.error.ErrorCode;
import dev.viren.maidbooking.common.money.Money;
import java.time.Instant;
import java.util.List;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

class PaymentStateTest {

    private static Payment initiated() {
        return Payment.initiate("p1", "b1", List.of("o1"), Money.ofRupees("600.00"), PaymentMethod.UPI, Instant.EPOCH);
    }

    @Test
    void initiate_startsInitiatedWithoutGatewayDetails() {
        Payment payment = initiated();

        assertThat(payment.status()).isEqualTo(PaymentStatus.INITIATED);
        assertThat(payment.gatewayReference()).isNull();
        assertThat(payment.succeeded()).isFalse();
    }

    @Test
    void succeed_initiated_movesToSucceededWithReference() {
        Payment payment = initiated();

        payment.succeed("MOCK-1");

        assertThat(payment.status()).isEqualTo(PaymentStatus.SUCCEEDED);
        assertThat(payment.gatewayReference()).isEqualTo("MOCK-1");
        assertThat(payment.failureReason()).isNull();
    }

    @Test
    void fail_initiated_movesToFailedWithReason() {
        Payment payment = initiated();

        payment.fail("MOCK-2", "Declined");

        assertThat(payment.status()).isEqualTo(PaymentStatus.FAILED);
        assertThat(payment.failureReason()).isEqualTo("Declined");
    }

    @Test
    void succeeded_rejectsEveryTransition() {
        Payment payment = initiated();
        payment.succeed("MOCK-1");

        assertIllegal(() -> payment.fail("MOCK-2", "late decline"));
        assertIllegal(() -> payment.succeed("MOCK-3"));
        assertThat(payment.gatewayReference()).isEqualTo("MOCK-1");
    }

    @Test
    void failed_rejectsEveryTransition() {
        Payment payment = initiated();
        payment.fail("MOCK-2", "Declined");

        assertIllegal(() -> payment.succeed("MOCK-3"));
    }

    private static void assertIllegal(ThrowingCallable action) {
        assertThatThrownBy(action).isInstanceOfSatisfying(DomainException.class,
                ex -> assertThat(ex.code()).isEqualTo(ErrorCode.ILLEGAL_STATE_TRANSITION));
    }
}

package dev.viren.maidbooking.payment.method;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.viren.maidbooking.common.error.DomainException;
import dev.viren.maidbooking.common.money.Money;
import dev.viren.maidbooking.payment.PaymentInstrument;
import dev.viren.maidbooking.payment.gateway.MockPaymentGateway;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

class PaymentMethodProcessorsTest {

    private final MockPaymentGateway gateway = new MockPaymentGateway();
    private final UpiPaymentProcessor upi = new UpiPaymentProcessor(gateway);
    private final CardPaymentProcessor card = new CardPaymentProcessor(gateway);
    private final WalletPaymentProcessor wallet = new WalletPaymentProcessor(gateway);
    private final Money amount = Money.ofRupees("600.00");

    @ParameterizedTest
    @ValueSource(strings = {"cust42@okicici", "a.b-c_d@ybl"})
    void upi_validVpa_isApproved(String vpa) {
        var result = upi.charge("p1", amount, new PaymentInstrument.Upi(vpa));

        assertThat(result.success()).isTrue();
        assertThat(result.reference()).startsWith("MOCK-");
    }

    @ParameterizedTest
    @ValueSource(strings = {"no-at-sign", "@okicici", "name@", "name@bank1"})
    void upi_malformedVpa_isRejectedBeforeCharging(String vpa) {
        assertThatThrownBy(() -> upi.validate(new PaymentInstrument.Upi(vpa))).isInstanceOf(DomainException.class);
    }

    @Test
    void upi_declinedVpa_returnsDeclinedResult() {
        var result = upi.charge("p1", amount, new PaymentInstrument.Upi("fail@upi"));

        assertThat(result.success()).isFalse();
        assertThat(result.message()).isEqualTo("Declined by mock gateway");
    }

    @Test
    void card_tokenWithoutPrefix_isRejected() {
        assertThatThrownBy(() -> card.validate(new PaymentInstrument.Card("4111111111111111")))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("tok_");
    }

    @Test
    void card_declinedToken_returnsDeclinedResult() {
        assertThat(card.charge("p1", amount, new PaymentInstrument.Card("tok_declined")).success()).isFalse();
    }

    @Test
    void wallet_blankId_isRejected() {
        assertThatThrownBy(() -> wallet.validate(new PaymentInstrument.Wallet(" "))).isInstanceOf(DomainException.class);
    }

    @Test
    void wallet_validId_isApproved() {
        assertThat(wallet.charge("p1", amount, new PaymentInstrument.Wallet("w-123")).success()).isTrue();
    }

    @Test
    void processor_givenAnotherMethodsInstrument_failsLoudly() {
        assertThatThrownBy(() -> upi.validate(new PaymentInstrument.Card("tok_visa")))
                .isInstanceOf(IllegalStateException.class);
    }
}

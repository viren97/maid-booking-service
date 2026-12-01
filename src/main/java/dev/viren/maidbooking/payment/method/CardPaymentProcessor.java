package dev.viren.maidbooking.payment.method;

import dev.viren.maidbooking.payment.PaymentInstrument;
import dev.viren.maidbooking.payment.PaymentMethod;
import dev.viren.maidbooking.payment.gateway.PaymentGateway;
import org.springframework.stereotype.Component;

/** Cards are charged by token only; raw card numbers never reach this service. */
@Component
public class CardPaymentProcessor extends AbstractPaymentProcessor<PaymentInstrument.Card> {

    public CardPaymentProcessor(PaymentGateway gateway) {
        super(PaymentInstrument.Card.class, gateway);
    }

    @Override
    public PaymentMethod key() {
        return PaymentMethod.CARD;
    }

    @Override
    protected void check(PaymentInstrument.Card card) {
        require(card.cardToken() != null && card.cardToken().startsWith("tok_"), "cardToken must start with tok_");
    }

    @Override
    protected String account(PaymentInstrument.Card card) {
        return card.cardToken();
    }
}

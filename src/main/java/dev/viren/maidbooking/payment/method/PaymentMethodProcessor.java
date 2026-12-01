package dev.viren.maidbooking.payment.method;

import dev.viren.maidbooking.common.money.Money;
import dev.viren.maidbooking.common.strategy.Keyed;
import dev.viren.maidbooking.payment.PaymentInstrument;
import dev.viren.maidbooking.payment.PaymentMethod;
import dev.viren.maidbooking.payment.gateway.GatewayResult;

/**
 * Strategy for one payment method: checks its details and charges through the gateway. Adding a method (say net
 * banking) is a new {@link PaymentInstrument} record and a new processor bean; {@code PaymentService} doesn't change.
 */
public interface PaymentMethodProcessor extends Keyed<PaymentMethod> {

    /** Rejects malformed details (400) before anything is charged. */
    void validate(PaymentInstrument instrument);

    GatewayResult charge(String paymentId, Money amount, PaymentInstrument instrument);
}

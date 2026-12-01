package dev.viren.maidbooking.payment.gateway;

import dev.viren.maidbooking.common.money.Money;
import dev.viren.maidbooking.payment.PaymentMethod;

/**
 * Port to the external payment provider. Only {@link MockPaymentGateway} exists; a real provider is another
 * implementation of this interface, with no change to payment code.
 */
public interface PaymentGateway {

    /**
     * Charges {@code amount} to {@code account} (card token, UPI VPA or wallet id).
     * {@code reference} is our payment id, which a real provider would use to de-duplicate retries.
     */
    GatewayResult charge(String reference, Money amount, PaymentMethod method, String account);

    /** Returns {@code amount} of an earlier charge, identified by the gateway's reference for that charge. */
    GatewayResult refund(String reference, String chargeReference, Money amount);
}

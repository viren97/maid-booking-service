package dev.viren.maidbooking.payment.method;

import dev.viren.maidbooking.common.error.DomainException;
import dev.viren.maidbooking.common.money.Money;
import dev.viren.maidbooking.payment.PaymentInstrument;
import dev.viren.maidbooking.payment.gateway.GatewayResult;
import dev.viren.maidbooking.payment.gateway.PaymentGateway;

/**
 * The steps every method shares (type check, validate, charge through the gateway), so each processor only says how
 * to validate its details and which account string to send.
 */
abstract class AbstractPaymentProcessor<I extends PaymentInstrument> implements PaymentMethodProcessor {

    private final Class<I> instrumentType;
    private final PaymentGateway gateway;

    AbstractPaymentProcessor(Class<I> instrumentType, PaymentGateway gateway) {
        this.instrumentType = instrumentType;
        this.gateway = gateway;
    }

    protected abstract void check(I instrument);

    protected abstract String account(I instrument);

    @Override
    public final void validate(PaymentInstrument instrument) {
        check(cast(instrument));
    }

    @Override
    public final GatewayResult charge(String paymentId, Money amount, PaymentInstrument instrument) {
        I typed = cast(instrument);
        check(typed);
        return gateway.charge(paymentId, amount, key(), account(typed));
    }

    private I cast(PaymentInstrument instrument) {
        if (!instrumentType.isInstance(instrument)) {
            throw new IllegalStateException(getClass().getSimpleName() + " cannot handle " + instrument.method());
        }
        return instrumentType.cast(instrument);
    }

    protected static void require(boolean condition, String message) {
        if (!condition) {
            throw DomainException.validation(message);
        }
    }
}

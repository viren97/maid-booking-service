package dev.viren.maidbooking.payment.method;

import dev.viren.maidbooking.payment.PaymentInstrument;
import dev.viren.maidbooking.payment.PaymentMethod;
import dev.viren.maidbooking.payment.gateway.PaymentGateway;
import org.springframework.stereotype.Component;

@Component
public class WalletPaymentProcessor extends AbstractPaymentProcessor<PaymentInstrument.Wallet> {

    public WalletPaymentProcessor(PaymentGateway gateway) {
        super(PaymentInstrument.Wallet.class, gateway);
    }

    @Override
    public PaymentMethod key() {
        return PaymentMethod.WALLET;
    }

    @Override
    protected void check(PaymentInstrument.Wallet wallet) {
        require(wallet.walletId() != null && !wallet.walletId().isBlank(), "walletId must not be blank");
    }

    @Override
    protected String account(PaymentInstrument.Wallet wallet) {
        return wallet.walletId();
    }
}

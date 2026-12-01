package dev.viren.maidbooking.payment.gateway;

import dev.viren.maidbooking.common.money.Money;
import dev.viren.maidbooking.payment.PaymentMethod;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Stands in for a real provider. Approves everything except a few fixed accounts, so a decline can be reproduced on
 * demand: VPA {@code fail@upi}, card token {@code tok_declined}, wallet {@code w-declined}.
 */
@Component
public class MockPaymentGateway implements PaymentGateway {

    public static final Set<String> DECLINED_ACCOUNTS = Set.of("fail@upi", "tok_declined", "w-declined");

    @Override
    public GatewayResult charge(String reference, Money amount, PaymentMethod method, String account) {
        String gatewayReference = "MOCK-" + UUID.randomUUID();
        if (DECLINED_ACCOUNTS.contains(account)) {
            return GatewayResult.declined(gatewayReference, "Declined by mock gateway");
        }
        return GatewayResult.approved(gatewayReference);
    }

    @Override
    public GatewayResult refund(String reference, String chargeReference, Money amount) {
        return GatewayResult.approved("MOCK-REFUND-" + UUID.randomUUID());
    }
}

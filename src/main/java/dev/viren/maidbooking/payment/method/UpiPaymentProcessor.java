package dev.viren.maidbooking.payment.method;

import dev.viren.maidbooking.payment.PaymentInstrument;
import dev.viren.maidbooking.payment.PaymentMethod;
import dev.viren.maidbooking.payment.gateway.PaymentGateway;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class UpiPaymentProcessor extends AbstractPaymentProcessor<PaymentInstrument.Upi> {

    /** name@bank, e.g. cust42@okicici. */
    private static final Pattern VPA = Pattern.compile("^[\\w.\\-]{2,256}@[a-zA-Z]{2,64}$");

    public UpiPaymentProcessor(PaymentGateway gateway) {
        super(PaymentInstrument.Upi.class, gateway);
    }

    @Override
    public PaymentMethod key() {
        return PaymentMethod.UPI;
    }

    @Override
    protected void check(PaymentInstrument.Upi upi) {
        require(upi.vpa() != null && VPA.matcher(upi.vpa()).matches(), "vpa must look like name@bank");
    }

    @Override
    protected String account(PaymentInstrument.Upi upi) {
        return upi.vpa();
    }
}

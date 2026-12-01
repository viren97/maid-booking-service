package dev.viren.maidbooking.payment;

import dev.viren.maidbooking.booking.Occurrence;
import dev.viren.maidbooking.common.money.Money;
import dev.viren.maidbooking.payment.gateway.GatewayResult;
import dev.viren.maidbooking.payment.gateway.PaymentGateway;
import dev.viren.maidbooking.payment.refund.RefundPolicy;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Refunds one cancelled, paid visit by the refund policy. Like a payment, the refund is saved as INITIATED before the
 * gateway is called. A gateway error leaves it INITIATED and does <b>not</b> undo the cancellation: the visit is
 * cancelled and its slot freed either way; the refund's status shows what still needs settling.
 */
@Service
public class RefundService {

    private final PaymentService paymentService;
    private final PaymentGateway gateway;
    private final RefundPolicy policy;
    private final RefundRepository refunds;
    private final Clock clock;

    public RefundService(PaymentService paymentService, PaymentGateway gateway, RefundPolicy policy,
                         RefundRepository refunds, Clock clock) {
        this.paymentService = paymentService;
        this.gateway = gateway;
        this.policy = policy;
        this.refunds = refunds;
        this.clock = clock;
    }

    public Refund refund(Occurrence visit) {
        Payment payment = paymentService.get(visit.paymentId());
        Instant now = clock.instant();
        Money amount = policy.refundFor(visit.price(), Duration.between(now, visit.range().start()));
        Refund refund = refunds.save(Refund.initiate(UUID.randomUUID().toString(), payment.id(), visit.id(), amount, now));

        if (amount.equals(Money.ZERO)) {
            refund.succeed(null);   // nothing to send back
            return refunds.save(refund);
        }
        GatewayResult result;
        try {
            result = gateway.refund(refund.id(), payment.gatewayReference(), amount);
        } catch (RuntimeException e) {
            return refund;   // outcome unknown: stays INITIATED
        }
        if (result.success()) {
            refund.succeed(result.reference());
        } else {
            refund.fail(result.reference(), result.message());
        }
        return refunds.save(refund);
    }
}

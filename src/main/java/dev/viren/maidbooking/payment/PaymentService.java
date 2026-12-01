package dev.viren.maidbooking.payment;

import dev.viren.maidbooking.booking.Booking;
import dev.viren.maidbooking.booking.BookingService;
import dev.viren.maidbooking.booking.Occurrence;
import dev.viren.maidbooking.booking.OccurrenceStatus;
import dev.viren.maidbooking.common.error.DomainException;
import dev.viren.maidbooking.common.error.ErrorCode;
import dev.viren.maidbooking.common.lock.StripedLockManager;
import dev.viren.maidbooking.common.money.Money;
import dev.viren.maidbooking.common.strategy.StrategyRegistry;
import dev.viren.maidbooking.payment.gateway.GatewayResult;
import dev.viren.maidbooking.payment.idempotency.IdempotencyStore;
import dev.viren.maidbooking.payment.method.PaymentMethodProcessor;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Takes payment for one or more visits of a booking, synchronously through the gateway.
 *
 * <ol>
 *   <li>Validate the payment details (before anything is claimed or charged).</li>
 *   <li>Claim the {@code Idempotency-Key}: a repeat returns the original payment; a reused key → 422; a duplicate
 *       still running → 409.</li>
 *   <li>Under the booking's lock: check the visits are awaiting payment, save the payment as INITIATED, charge, then
 *       move it to SUCCEEDED (and confirm the visits) or FAILED. The lock stops a cancellation from interleaving
 *       with a payment on the same booking.</li>
 * </ol>
 *
 * A declined charge is recorded as FAILED and the visits stay PENDING_PAYMENT, so the customer can pay again with a
 * new key. If the gateway gives no answer, the payment stays INITIATED and the call fails with 502. Paying for several visits at once or one at a time is the caller's choice; that is how a recurring
 * booking is paid per visit.
 */
@Service
public class PaymentService {

    private final BookingService bookingService;
    private final StrategyRegistry<PaymentMethod, PaymentMethodProcessor> processors;
    private final IdempotencyStore idempotency;
    private final PaymentRepository payments;
    private final StripedLockManager bookingLocks;
    private final Clock clock;

    public PaymentService(BookingService bookingService, List<PaymentMethodProcessor> processors,
                          IdempotencyStore idempotency, PaymentRepository payments, StripedLockManager bookingLocks,
                          Clock clock) {
        this.bookingService = bookingService;
        this.processors = StrategyRegistry.of(PaymentMethod.class, processors);
        this.idempotency = idempotency;
        this.payments = payments;
        this.bookingLocks = bookingLocks;
        this.clock = clock;
    }

    /** The payment, and whether it is a replay of an earlier request with the same key. */
    public record PaymentOutcome(Payment payment, boolean replayed) {
    }

    public PaymentOutcome pay(PayCommand command) {
        PaymentMethodProcessor processor = processors.get(command.instrument().method());
        processor.validate(command.instrument());

        if (idempotency.claim(command.idempotencyKey(), command.fingerprint())
                instanceof IdempotencyStore.Claim.Completed completed) {
            return new PaymentOutcome(get(completed.paymentId()), true);
        }
        try {
            Payment payment = bookingLocks.withLock(command.bookingId(), () -> charge(command, processor));
            idempotency.complete(command.idempotencyKey(), payment.id());
            return new PaymentOutcome(payment, false);
        } catch (GatewayCallFailed e) {
            // Outcome unknown: the money may have moved. Keep the key on the INITIATED payment so a retry with the
            // same key shows it instead of charging again.
            idempotency.complete(command.idempotencyKey(), e.paymentId);
            throw new DomainException(ErrorCode.GATEWAY_ERROR, "The payment gateway did not answer; payment "
                    + e.paymentId + " is INITIATED. Retry with the same Idempotency-Key to see its status.");
        } catch (RuntimeException e) {
            idempotency.release(command.idempotencyKey());
            throw e;
        }
    }

    public Payment get(String id) {
        return payments.findById(id).orElseThrow(() -> DomainException.notFound("Payment", id));
    }

    private Payment charge(PayCommand command, PaymentMethodProcessor processor) {
        Booking booking = bookingService.get(command.bookingId());
        List<Occurrence> visits = visitsToPay(booking, command.occurrenceIds());
        Money amount = visits.stream().map(Occurrence::price).reduce(Money.ZERO, Money::plus);

        // Recorded before calling out, so an attempt is never lost even if the call never returns.
        Payment payment = payments.save(Payment.initiate(UUID.randomUUID().toString(), booking.id(),
                visits.stream().map(Occurrence::id).toList(), amount, command.instrument().method(), clock.instant()));

        GatewayResult result;
        try {
            result = processor.charge(payment.id(), amount, command.instrument());
        } catch (RuntimeException e) {
            throw new GatewayCallFailed(payment.id(), e);
        }

        if (result.success()) {
            payment.succeed(result.reference());
            visits.forEach(visit -> visit.confirm(payment.id()));
        } else {
            payment.fail(result.reference(), result.message());
        }
        return payments.save(payment);
    }

    /** The gateway threw instead of answering; the payment it was charging stays INITIATED. */
    private static final class GatewayCallFailed extends RuntimeException {
        private final String paymentId;

        GatewayCallFailed(String paymentId, RuntimeException cause) {
            super(cause);
            this.paymentId = paymentId;
        }
    }

    private static List<Occurrence> visitsToPay(Booking booking, List<String> occurrenceIds) {
        if (occurrenceIds.isEmpty()) {
            List<Occurrence> pending = booking.occurrencesWithStatus(OccurrenceStatus.PENDING_PAYMENT);
            if (pending.isEmpty()) {
                throw new DomainException(ErrorCode.ILLEGAL_STATE_TRANSITION,
                        "Booking " + booking.id() + " has no visits awaiting payment");
            }
            return pending;
        }
        List<Occurrence> visits = occurrenceIds.stream().map(booking::occurrence).toList();
        visits.stream()
                .filter(visit -> visit.status() != OccurrenceStatus.PENDING_PAYMENT)
                .findFirst()
                .ifPresent(visit -> {
                    throw new DomainException(ErrorCode.ILLEGAL_STATE_TRANSITION,
                            "Visit " + visit.id() + " is " + visit.status() + ", not awaiting payment");
                });
        return visits;
    }
}

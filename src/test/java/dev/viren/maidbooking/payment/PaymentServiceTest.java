package dev.viren.maidbooking.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.viren.maidbooking.booking.Booking;
import dev.viren.maidbooking.booking.BookingStatus;
import dev.viren.maidbooking.booking.Occurrence;
import dev.viren.maidbooking.booking.OccurrenceStatus;
import dev.viren.maidbooking.common.error.DomainException;
import dev.viren.maidbooking.common.error.ErrorCode;
import dev.viren.maidbooking.common.lock.StripedLockManager;
import dev.viren.maidbooking.common.money.Money;
import dev.viren.maidbooking.payment.PaymentService.PaymentOutcome;
import dev.viren.maidbooking.payment.idempotency.InMemoryIdempotencyStore;
import dev.viren.maidbooking.payment.method.CardPaymentProcessor;
import dev.viren.maidbooking.payment.method.UpiPaymentProcessor;
import dev.viren.maidbooking.payment.method.WalletPaymentProcessor;
import dev.viren.maidbooking.support.TestServices;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

class PaymentServiceTest {

    private static final PaymentInstrument UPI = new PaymentInstrument.Upi("cust42@okicici");
    private static final PaymentInstrument DECLINED = new PaymentInstrument.Upi("fail@upi");

    private final TestServices services = new TestServices();
    private final InMemoryPaymentRepository payments = new InMemoryPaymentRepository();
    private final PaymentService paymentService = new PaymentService(services.bookingService,
            List.of(new CardPaymentProcessor(services.gateway), new UpiPaymentProcessor(services.gateway),
                    new WalletPaymentProcessor(services.gateway)),
            new InMemoryIdempotencyStore(), payments, new StripedLockManager(), services.clock);
    private final Booking booking = services.bookMondays(4);   // 4 visits × ₹600

    private PaymentOutcome pay(String key, List<String> visitIds, PaymentInstrument instrument) {
        return paymentService.pay(new PayCommand(booking.id(), key, visitIds, instrument));
    }

    private List<String> ids(int... indexes) {
        List<String> ids = new ArrayList<>();
        for (int index : indexes) {
            ids.add(booking.occurrences().get(index).id());
        }
        return ids;
    }

    @Test
    void pay_noVisitsGiven_chargesEveryPendingVisitAndConfirmsThem() {
        PaymentOutcome outcome = pay("k1", null, UPI);

        Payment payment = outcome.payment();
        assertThat(outcome.replayed()).isFalse();
        assertThat(payment.status()).isEqualTo(PaymentStatus.SUCCEEDED);
        assertThat(payment.amount()).isEqualTo(Money.ofRupees("2400.00"));
        assertThat(payment.occurrenceIds()).hasSize(4);
        assertThat(booking.occurrences()).allSatisfy(visit -> {
            assertThat(visit.status()).isEqualTo(OccurrenceStatus.CONFIRMED);
            assertThat(visit.paymentId()).isEqualTo(payment.id());
        });
        assertThat(booking.status()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    void pay_paymentIsSavedAsInitiatedBeforeTheGatewayIsCalled() {
        List<PaymentStatus> statusSeenByGateway = new ArrayList<>();
        services.gateway.onCharge = reference ->
                statusSeenByGateway.add(payments.findById(reference).orElseThrow().status());

        Payment payment = pay("k1", null, UPI).payment();

        assertThat(statusSeenByGateway).containsExactly(PaymentStatus.INITIATED);
        assertThat(payment.status()).isEqualTo(PaymentStatus.SUCCEEDED);
        assertThat(payment.gatewayReference()).startsWith("MOCK-");
    }

    @Test
    void pay_gatewayDoesNotAnswer_paymentStaysInitiatedAndRetryWithSameKeyDoesNotChargeAgain() {
        services.gateway.unavailable = true;

        assertCode(() -> pay("k1", null, UPI), ErrorCode.GATEWAY_ERROR);

        services.gateway.unavailable = false;
        PaymentOutcome retry = pay("k1", null, UPI);
        assertThat(retry.replayed()).isTrue();
        assertThat(retry.payment().status()).isEqualTo(PaymentStatus.INITIATED);
        assertThat(services.gateway.charges.get()).isEqualTo(1);
        assertThat(booking.occurrencesWithStatus(OccurrenceStatus.PENDING_PAYMENT)).hasSize(4);
    }

    @Test
    void pay_oneVisitOfARecurringBooking_confirmsOnlyThatVisit() {
        Payment payment = pay("k1", ids(0), UPI).payment();

        assertThat(payment.amount()).isEqualTo(Money.ofRupees("600.00"));
        assertThat(booking.occurrences()).extracting(Occurrence::status).containsExactly(
                OccurrenceStatus.CONFIRMED, OccurrenceStatus.PENDING_PAYMENT,
                OccurrenceStatus.PENDING_PAYMENT, OccurrenceStatus.PENDING_PAYMENT);
        assertThat(booking.status()).isEqualTo(BookingStatus.PENDING_PAYMENT);
    }

    @Test
    void pay_declined_recordsFailedPaymentAndVisitsStayPending_thenANewKeySucceeds() {
        Payment declined = pay("k1", null, DECLINED).payment();

        assertThat(declined.status()).isEqualTo(PaymentStatus.FAILED);
        assertThat(declined.failureReason()).isEqualTo("Declined by mock gateway");
        assertThat(payments.findById(declined.id())).contains(declined);
        assertThat(booking.occurrencesWithStatus(OccurrenceStatus.PENDING_PAYMENT)).hasSize(4);

        assertThat(pay("k2", null, UPI).payment().succeeded()).isTrue();
    }

    @Test
    void pay_sameKeySameRequest_returnsOriginalPaymentAndChargesOnce() {
        Payment first = pay("k1", ids(0, 1), UPI).payment();

        PaymentOutcome replay = pay("k1", ids(1, 0), UPI);   // same visits, other order

        assertThat(replay.replayed()).isTrue();
        assertThat(replay.payment()).isEqualTo(first);
        assertThat(services.gateway.charges.get()).isEqualTo(1);
    }

    @Test
    void pay_sameKeyDifferentVisits_isRejectedAsKeyReused() {
        pay("k1", ids(0), UPI);

        assertCode(() -> pay("k1", ids(1), UPI), ErrorCode.IDEMPOTENCY_KEY_REUSED);
        assertThat(booking.occurrences().get(1).status()).isEqualTo(OccurrenceStatus.PENDING_PAYMENT);
    }

    @Test
    void pay_visitAlreadyPaid_isIllegalStateAndKeyCanBeReused() {
        pay("k1", ids(0), UPI);

        assertCode(() -> pay("k2", ids(0, 1), UPI), ErrorCode.ILLEGAL_STATE_TRANSITION);
        assertThat(booking.occurrences().get(1).status()).isEqualTo(OccurrenceStatus.PENDING_PAYMENT);
        assertThat(pay("k2", ids(1), UPI).payment().succeeded()).isTrue();   // key was released after the error
    }

    @Test
    void pay_nothingLeftToPay_isIllegalState() {
        pay("k1", null, UPI);

        assertCode(() -> pay("k2", null, UPI), ErrorCode.ILLEGAL_STATE_TRANSITION);
    }

    @Test
    void pay_visitFromAnotherBooking_isNotFound() {
        assertCode(() -> pay("k1", List.of("someone-elses-visit"), UPI), ErrorCode.NOT_FOUND);
        assertThat(services.gateway.charges.get()).isZero();
    }

    @Test
    void pay_malformedVpa_isRejectedBeforeTheKeyIsClaimed() {
        assertCode(() -> pay("k1", null, new PaymentInstrument.Upi("bad")), ErrorCode.VALIDATION_FAILED);

        assertThat(pay("k1", null, UPI).payment().succeeded()).isTrue();
    }

    @Test
    void pay_twentyConcurrentRequestsSameKey_chargesExactlyOnce() throws Exception {
        int threads = 20;
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<Future<?>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    try {
                        pay("k1", null, UPI);
                    } catch (DomainException e) {
                        assertThat(e.code()).isEqualTo(ErrorCode.REQUEST_IN_PROGRESS);
                    }
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> future : futures) {
                future.get();
            }
        } finally {
            pool.shutdownNow();
        }

        assertThat(services.gateway.charges.get()).isEqualTo(1);
        assertThat(booking.status()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    void get_unknownPayment_isNotFound() {
        assertCode(() -> paymentService.get("nope"), ErrorCode.NOT_FOUND);
    }

    private static void assertCode(ThrowingCallable action, ErrorCode code) {
        assertThatThrownBy(action).isInstanceOfSatisfying(DomainException.class, ex -> assertThat(ex.code()).isEqualTo(code));
    }
}

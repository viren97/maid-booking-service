package dev.viren.maidbooking.cancellation;

import static dev.viren.maidbooking.support.TestData.IST;
import static dev.viren.maidbooking.support.TestData.MONDAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.viren.maidbooking.booking.Booking;
import dev.viren.maidbooking.booking.BookingStatus;
import dev.viren.maidbooking.booking.Occurrence;
import dev.viren.maidbooking.booking.OccurrenceStatus;
import dev.viren.maidbooking.common.error.DomainException;
import dev.viren.maidbooking.common.error.ErrorCode;
import dev.viren.maidbooking.common.money.Money;
import dev.viren.maidbooking.payment.PayCommand;
import dev.viren.maidbooking.payment.PaymentInstrument;
import dev.viren.maidbooking.payment.PaymentStatus;
import dev.viren.maidbooking.payment.Refund;
import dev.viren.maidbooking.payment.RefundService;
import dev.viren.maidbooking.payment.refund.TieredRefundPolicy;
import dev.viren.maidbooking.schedule.Reservation;
import dev.viren.maidbooking.support.TestServices;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

class CancellationServiceTest {

    private final TestServices services = new TestServices();   // now = Tue 1 Dec 12:00
    private final CancellationService cancellations = services.cancellationService;
    private final Booking booking = services.bookMondays(4);   // Mondays 7–28 Dec, 09:00–11:00, ₹600 each

    private Occurrence visit(int index) {
        return booking.occurrences().get(index);
    }

    /** The same services, but with "now" moved to {@code now} (IST) for cancelling. */
    private CancellationService cancellingAt(LocalDateTime now) {
        Clock clock = Clock.fixed(now.atZone(IST).toInstant(), IST);
        RefundService refunds = new RefundService(services.paymentService, services.gateway, new TieredRefundPolicy(),
                services.refunds, clock);
        return new CancellationService(services.bookingService, services.availability, refunds, services.bookingLocks, clock);
    }

    @Test
    void cancelOccurrence_unpaid_cancelsFreesSlotAndRefundsNothing() {
        CancellationResult result = cancellations.cancelOccurrence(booking.id(), visit(1).id());

        assertThat(visit(1).status()).isEqualTo(OccurrenceStatus.CANCELLED);
        assertThat(result.cancelledOccurrenceIds()).containsExactly(visit(1).id());
        assertThat(result.refunds()).isEmpty();
        assertThat(services.schedules.forMaid("asha").reservations())
                .extracting(Reservation::occurrenceId)
                .doesNotContain(visit(1).id())
                .hasSize(3);
        assertThat(services.availability.isAvailable(services.maids.findById("asha").orElseThrow(),
                List.of(visit(1).range()))).isTrue();
    }

    @Test
    void cancelOccurrence_paidWithMoreThanADayNotice_refundsInFull() {
        services.payAll(booking);

        CancellationResult result = cancellations.cancelOccurrence(booking.id(), visit(0).id());

        Refund refund = result.refunds().get(0);
        assertThat(refund.amount()).isEqualTo(Money.ofRupees("600.00"));
        assertThat(refund.status()).isEqualTo(PaymentStatus.SUCCEEDED);
        assertThat(refund.paymentId()).isEqualTo(visit(0).paymentId());
        assertThat(services.gateway.refunds.get()).isEqualTo(1);
        assertThat(booking.status()).isEqualTo(BookingStatus.CONFIRMED);   // the other 3 are still confirmed
    }

    @Test
    void cancelOccurrence_threeHoursNotice_refundsHalf() {
        services.payAll(booking);

        CancellationResult result = cancellingAt(MONDAY.atTime(6, 0)).cancelOccurrence(booking.id(), visit(0).id());

        assertThat(result.refunds().get(0).amount()).isEqualTo(Money.ofRupees("300.00"));
    }

    @Test
    void cancelOccurrence_underTwoHoursNotice_recordsZeroRefundWithoutCallingGateway() {
        services.payAll(booking);

        CancellationResult result = cancellingAt(MONDAY.atTime(8, 0)).cancelOccurrence(booking.id(), visit(0).id());

        assertThat(result.refunds().get(0).amount()).isEqualTo(Money.ZERO);
        assertThat(result.refunds().get(0).status()).isEqualTo(PaymentStatus.SUCCEEDED);
        assertThat(services.gateway.refunds.get()).isZero();
    }

    @Test
    void cancelOccurrence_alreadyStarted_isNotAllowed() {
        assertCode(() -> cancellingAt(MONDAY.atTime(9, 30)).cancelOccurrence(booking.id(), visit(0).id()),
                ErrorCode.CANCELLATION_NOT_ALLOWED);
        assertThat(visit(0).status()).isEqualTo(OccurrenceStatus.PENDING_PAYMENT);
    }

    @Test
    void cancelOccurrence_twice_isIllegalStateTransition() {
        cancellations.cancelOccurrence(booking.id(), visit(0).id());

        assertCode(() -> cancellations.cancelOccurrence(booking.id(), visit(0).id()), ErrorCode.ILLEGAL_STATE_TRANSITION);
    }

    @Test
    void cancelOccurrence_unknownVisit_isNotFound() {
        assertCode(() -> cancellations.cancelOccurrence(booking.id(), "nope"), ErrorCode.NOT_FOUND);
    }

    @Test
    void cancelSeries_cancelsEveryUpcomingVisitAndRefundsThePaidOnes() {
        services.payAll(booking);
        cancellations.cancelOccurrence(booking.id(), visit(1).id());

        CancellationResult result = cancellations.cancelSeries(booking.id());

        assertThat(result.cancelledOccurrenceIds()).containsExactly(visit(0).id(), visit(2).id(), visit(3).id());
        assertThat(result.refunds()).hasSize(3).allSatisfy(refund ->
                assertThat(refund.amount()).isEqualTo(Money.ofRupees("600.00")));
        assertThat(booking.status()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(services.schedules.forMaid("asha").reservations()).isEmpty();
    }

    @Test
    void cancelSeries_leavesVisitsThatAlreadyStartedAlone() {
        // Monday 14 Dec 10:00: visit 0 is over and visit 1 is in progress
        CancellationResult result = cancellingAt(MONDAY.plusWeeks(1).atTime(10, 0)).cancelSeries(booking.id());

        assertThat(result.cancelledOccurrenceIds()).containsExactly(visit(2).id(), visit(3).id());
        assertThat(visit(0).status()).isEqualTo(OccurrenceStatus.PENDING_PAYMENT);
        assertThat(visit(1).status()).isEqualTo(OccurrenceStatus.PENDING_PAYMENT);
    }

    @Test
    void cancelSeries_nothingUpcoming_isIllegalStateTransition() {
        cancellations.cancelSeries(booking.id());

        assertCode(() -> cancellations.cancelSeries(booking.id()), ErrorCode.ILLEGAL_STATE_TRANSITION);
    }

    @Test
    void cancel_gatewayDoesNotAnswerForRefund_visitStillCancelledAndRefundStaysInitiated() {
        services.payAll(booking);
        services.gateway.unavailable = true;

        CancellationResult result = cancellations.cancelOccurrence(booking.id(), visit(0).id());

        assertThat(visit(0).status()).isEqualTo(OccurrenceStatus.CANCELLED);
        assertThat(result.refunds().get(0).status()).isEqualTo(PaymentStatus.INITIATED);
        assertThat(services.refunds.findById(result.refunds().get(0).id())).isPresent();
    }

    /** Pay and cancel race on one booking: either order is fine, but never a charge without its refunds. */
    @RepeatedTest(25)
    void payAndCancelAtTheSameTime_endInOneConsistentState() {
        CountDownLatch start = new CountDownLatch(1);
        CompletableFuture<Void> pay = CompletableFuture.runAsync(() -> {
            await(start);
            try {
                services.paymentService.pay(new PayCommand(booking.id(), "race", null,
                        new PaymentInstrument.Upi("cust42@okicici")));
            } catch (DomainException cancelledFirst) {
                assertThat(cancelledFirst.code()).isEqualTo(ErrorCode.ILLEGAL_STATE_TRANSITION);
            }
        });
        CompletableFuture<CancellationResult> cancel =
                CompletableFuture.supplyAsync(() -> { await(start); return cancellations.cancelSeries(booking.id()); });
        start.countDown();
        pay.join();
        CancellationResult result = cancel.join();

        assertThat(booking.status()).isEqualTo(BookingStatus.CANCELLED);
        if (services.gateway.charges.get() == 1) {
            assertThat(result.refunds()).hasSize(4);   // paid first, then cancelled: every visit refunded
        } else {
            assertThat(services.gateway.charges.get()).isZero();   // cancelled first: nothing left to pay
            assertThat(result.refunds()).isEmpty();
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    private static void assertCode(ThrowingCallable action, ErrorCode code) {
        assertThatThrownBy(action).isInstanceOfSatisfying(DomainException.class, ex -> assertThat(ex.code()).isEqualTo(code));
    }
}

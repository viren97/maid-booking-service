package dev.viren.maidbooking.booking;

import static dev.viren.maidbooking.support.TestData.MONDAY;
import static dev.viren.maidbooking.support.TestData.visit;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.viren.maidbooking.common.error.DomainException;
import dev.viren.maidbooking.common.error.ErrorCode;
import dev.viren.maidbooking.common.money.Money;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

class OccurrenceStateTest {

    private static Occurrence newVisit() {
        return new Occurrence("o1", "b1", visit(MONDAY, "09:00", "11:00"), Money.ofRupees("600.00"));
    }

    @Test
    void newVisit_isPendingPaymentAndUnpaid() {
        Occurrence visit = newVisit();

        assertThat(visit.status()).isEqualTo(OccurrenceStatus.PENDING_PAYMENT);
        assertThat(visit.isPaid()).isFalse();
    }

    @Test
    void confirm_pendingVisit_movesToConfirmedAndRecordsPayment() {
        Occurrence visit = newVisit();

        visit.confirm("p1");

        assertThat(visit.status()).isEqualTo(OccurrenceStatus.CONFIRMED);
        assertThat(visit.paymentId()).isEqualTo("p1");
        assertThat(visit.isPaid()).isTrue();
    }

    @Test
    void cancel_pendingVisit_movesToCancelledUnpaid() {
        Occurrence visit = newVisit();

        visit.cancel();

        assertThat(visit.status()).isEqualTo(OccurrenceStatus.CANCELLED);
        assertThat(visit.isPaid()).isFalse();
    }

    @Test
    void cancel_confirmedVisit_movesToCancelledAndKeepsPaymentForRefund() {
        Occurrence visit = newVisit();
        visit.confirm("p1");

        visit.cancel();

        assertThat(visit.status()).isEqualTo(OccurrenceStatus.CANCELLED);
        assertThat(visit.paymentId()).isEqualTo("p1");
    }

    @Test
    void confirm_confirmedVisit_throwsIllegalStateTransition() {
        Occurrence visit = newVisit();
        visit.confirm("p1");

        assertIllegal(() -> visit.confirm("p2"), "cannot move from CONFIRMED to CONFIRMED");
        assertThat(visit.paymentId()).isEqualTo("p1");
    }

    @Test
    void cancelled_rejectsEveryTransition() {
        Occurrence visit = newVisit();
        visit.cancel();

        assertIllegal(() -> visit.confirm("p1"), "cannot move from CANCELLED to CONFIRMED");
        assertIllegal(visit::cancel, "cannot move from CANCELLED to CANCELLED");
    }

    private static void assertIllegal(ThrowingCallable action, String message) {
        assertThatThrownBy(action)
                .isInstanceOfSatisfying(DomainException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.ILLEGAL_STATE_TRANSITION))
                .hasMessageContaining(message);
    }
}

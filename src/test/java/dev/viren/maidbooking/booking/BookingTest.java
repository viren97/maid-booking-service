package dev.viren.maidbooking.booking;

import static dev.viren.maidbooking.support.TestData.MONDAY;
import static dev.viren.maidbooking.support.TestData.visit;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.viren.maidbooking.common.error.DomainException;
import dev.viren.maidbooking.common.money.Money;
import dev.viren.maidbooking.maid.ServiceType;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class BookingTest {

    private final Occurrence first = new Occurrence("o1", "b1", visit(MONDAY, "09:00", "11:00"), Money.ofRupees("600.00"));
    private final Occurrence second = new Occurrence("o2", "b1", visit(MONDAY.plusWeeks(1), "09:00", "11:00"), Money.ofRupees("600.00"));
    // passed out of order on purpose: the booking sorts its visits by time
    private final Booking booking = new Booking("b1", "cust-42", "asha", ServiceType.CLEANING, BookingType.RECURRING,
            List.of(second, first), Instant.EPOCH);

    @Test
    void occurrences_areSortedByTime() {
        assertThat(booking.occurrences()).containsExactly(first, second);
    }

    @Test
    void status_allVisitsPending_isPendingPayment() {
        assertThat(booking.status()).isEqualTo(BookingStatus.PENDING_PAYMENT);
    }

    @Test
    void status_somePaidSomePending_isPendingPayment() {
        first.confirm("p1");

        assertThat(booking.status()).isEqualTo(BookingStatus.PENDING_PAYMENT);
    }

    @Test
    void status_allPaid_isConfirmed() {
        first.confirm("p1");
        second.confirm("p1");

        assertThat(booking.status()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    void status_cancelledVisitsAreIgnored_restConfirmed_isConfirmed() {
        first.cancel();
        second.confirm("p1");

        assertThat(booking.status()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    void status_allCancelled_isCancelled() {
        first.cancel();
        second.cancel();

        assertThat(booking.status()).isEqualTo(BookingStatus.CANCELLED);
    }

    @Test
    void totalAmount_sumsEveryVisit() {
        assertThat(booking.totalAmount()).isEqualTo(Money.ofRupees("1200.00"));
    }

    @Test
    void occurrence_unknownId_throwsNotFound() {
        assertThatThrownBy(() -> booking.occurrence("nope")).isInstanceOf(DomainException.class)
                .hasMessageContaining("Visit nope of booking b1 not found");
    }
}

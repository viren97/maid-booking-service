package dev.viren.maidbooking.cancellation;

import dev.viren.maidbooking.booking.Booking;
import dev.viren.maidbooking.payment.Refund;
import java.util.List;

/** What a cancellation did: which visits it cancelled and the refund for each one that was paid. */
public record CancellationResult(Booking booking, List<String> cancelledOccurrenceIds, List<Refund> refunds) {

    public CancellationResult {
        cancelledOccurrenceIds = List.copyOf(cancelledOccurrenceIds);
        refunds = List.copyOf(refunds);
    }
}

package dev.viren.maidbooking.cancellation.api;

import dev.viren.maidbooking.booking.BookingStatus;
import dev.viren.maidbooking.cancellation.CancellationResult;
import dev.viren.maidbooking.payment.PaymentStatus;
import dev.viren.maidbooking.payment.Refund;
import java.util.List;

public record CancellationResponse(
        String bookingId,
        BookingStatus bookingStatus,
        List<String> cancelledOccurrenceIds,
        List<RefundResponse> refunds) {

    public record RefundResponse(String id, String occurrenceId, String paymentId, String amount, PaymentStatus status) {

        static RefundResponse from(Refund refund) {
            return new RefundResponse(refund.id(), refund.occurrenceId(), refund.paymentId(),
                    refund.amount().toRupees(), refund.status());
        }
    }

    static CancellationResponse from(CancellationResult result) {
        return new CancellationResponse(result.booking().id(), result.booking().status(),
                result.cancelledOccurrenceIds(), result.refunds().stream().map(RefundResponse::from).toList());
    }
}

package dev.viren.maidbooking.payment.api;

import dev.viren.maidbooking.common.web.ApiTime;
import dev.viren.maidbooking.payment.Payment;
import dev.viren.maidbooking.payment.PaymentMethod;
import dev.viren.maidbooking.payment.PaymentStatus;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

public record PaymentResponse(
        String id,
        String bookingId,
        List<String> occurrenceIds,
        String amount,
        PaymentMethod method,
        PaymentStatus status,
        String gatewayReference,
        String failureReason,
        OffsetDateTime createdAt) {

    static PaymentResponse from(Payment payment, ZoneId zone) {
        return new PaymentResponse(payment.id(), payment.bookingId(), payment.occurrenceIds(),
                payment.amount().toRupees(), payment.method(), payment.status(), payment.gatewayReference(),
                payment.failureReason(), ApiTime.toOffset(payment.createdAt(), zone));
    }
}

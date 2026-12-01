package dev.viren.maidbooking.booking.api;

import dev.viren.maidbooking.booking.Booking;
import dev.viren.maidbooking.booking.BookingStatus;
import dev.viren.maidbooking.booking.BookingType;
import dev.viren.maidbooking.booking.Occurrence;
import dev.viren.maidbooking.booking.OccurrenceStatus;
import dev.viren.maidbooking.common.web.ApiTime;
import dev.viren.maidbooking.maid.ServiceType;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

public record BookingResponse(
        String id,
        BookingType type,
        BookingStatus status,
        String customerId,
        String maidId,
        ServiceType serviceType,
        String totalAmount,
        List<OccurrenceResponse> occurrences) {

    public record OccurrenceResponse(
            String id,
            OffsetDateTime startAt,
            OffsetDateTime endAt,
            String price,
            OccurrenceStatus status,
            String paymentId) {

        static OccurrenceResponse from(Occurrence occurrence, ZoneId zone) {
            return new OccurrenceResponse(occurrence.id(),
                    ApiTime.toOffset(occurrence.range().start(), zone),
                    ApiTime.toOffset(occurrence.range().end(), zone),
                    occurrence.price().toRupees(), occurrence.status(), occurrence.paymentId());
        }
    }

    public static BookingResponse from(Booking booking, ZoneId zone) {
        return new BookingResponse(booking.id(), booking.type(), booking.status(), booking.customerId(),
                booking.maidId(), booking.serviceType(), booking.totalAmount().toRupees(),
                booking.occurrences().stream().map(occurrence -> OccurrenceResponse.from(occurrence, zone)).toList());
    }
}

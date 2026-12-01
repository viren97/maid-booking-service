package dev.viren.maidbooking.booking.api;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import dev.viren.maidbooking.booking.request.BookingRequest;
import dev.viren.maidbooking.booking.request.InstantBookingRequest;
import dev.viren.maidbooking.booking.request.RecurringBookingRequest;
import dev.viren.maidbooking.booking.request.ScheduledBookingRequest;
import dev.viren.maidbooking.common.time.RecurrenceRule;
import dev.viren.maidbooking.maid.ServiceType;
import io.swagger.v3.oas.annotations.media.DiscriminatorMapping;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.EnumSet;
import java.util.List;

/** The JSON body of {@code POST /bookings}; {@code type} picks the shape. Mapped to the domain {@link BookingRequest}. */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = CreateBookingRequest.Instant.class, name = "INSTANT"),
        @JsonSubTypes.Type(value = CreateBookingRequest.Scheduled.class, name = "SCHEDULED"),
        @JsonSubTypes.Type(value = CreateBookingRequest.Recurring.class, name = "RECURRING")})
@Schema(oneOf = {CreateBookingRequest.Instant.class, CreateBookingRequest.Scheduled.class, CreateBookingRequest.Recurring.class},
        discriminatorProperty = "type",
        discriminatorMapping = {
                @DiscriminatorMapping(value = "INSTANT", schema = CreateBookingRequest.Instant.class),
                @DiscriminatorMapping(value = "SCHEDULED", schema = CreateBookingRequest.Scheduled.class),
                @DiscriminatorMapping(value = "RECURRING", schema = CreateBookingRequest.Recurring.class)})
public sealed interface CreateBookingRequest {

    BookingRequest toDomain();

    @Schema(name = "InstantBooking", description = "One visit starting now")
    record Instant(
            @Schema(example = "cust-42") @NotBlank String customerId,
            @NotBlank String maidId,
            @Schema(example = "CLEANING") @NotNull ServiceType serviceType,
            @Schema(example = "60") @NotNull @Positive Integer durationMinutes) implements CreateBookingRequest {

        @Override
        public BookingRequest toDomain() {
            return new InstantBookingRequest(customerId, maidId, serviceType, Duration.ofMinutes(durationMinutes));
        }
    }

    @Schema(name = "ScheduledBooking", description = "One visit at a future time")
    record Scheduled(
            @Schema(example = "cust-7") @NotBlank String customerId,
            @NotBlank String maidId,
            @Schema(example = "CLEANING") @NotNull ServiceType serviceType,
            @Schema(example = "2026-12-09T10:00:00+05:30") @NotNull OffsetDateTime startAt,
            @Schema(example = "60") @NotNull @Positive Integer durationMinutes) implements CreateBookingRequest {

        @Override
        public BookingRequest toDomain() {
            return new ScheduledBookingRequest(customerId, maidId, serviceType, startAt.toInstant(),
                    Duration.ofMinutes(durationMinutes));
        }
    }

    @Schema(name = "RecurringBooking", description = "One visit per matching date of a repeating slot")
    record Recurring(
            @Schema(example = "cust-42") @NotBlank String customerId,
            @NotBlank String maidId,
            @Schema(example = "CLEANING") @NotNull ServiceType serviceType,
            @Valid @NotNull Recurrence recurrence) implements CreateBookingRequest {

        @Override
        public BookingRequest toDomain() {
            return new RecurringBookingRequest(customerId, maidId, serviceType, recurrence.toRule());
        }
    }

    record Recurrence(
            @Schema(example = "[\"MONDAY\"]") @NotEmpty List<@NotNull DayOfWeek> daysOfWeek,
            @Schema(type = "string", example = "09:00") @NotNull LocalTime startTime,
            @Schema(example = "120") @NotNull @Positive Integer durationMinutes,
            @Schema(example = "2026-12-07") @NotNull LocalDate fromDate,
            @Schema(example = "2026-12-30") @NotNull LocalDate untilDate) {

        RecurrenceRule toRule() {
            return new RecurrenceRule(EnumSet.copyOf(daysOfWeek), startTime, Duration.ofMinutes(durationMinutes),
                    fromDate, untilDate);
        }
    }
}

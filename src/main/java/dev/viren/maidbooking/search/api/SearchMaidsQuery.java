package dev.viren.maidbooking.search.api;

import dev.viren.maidbooking.common.money.Money;
import dev.viren.maidbooking.common.time.RecurrenceRule;
import dev.viren.maidbooking.common.time.TimeRange;
import dev.viren.maidbooking.maid.Gender;
import dev.viren.maidbooking.maid.Locality;
import dev.viren.maidbooking.maid.ServiceType;
import dev.viren.maidbooking.search.MaidSearchCriteria;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * Query parameters for {@code GET /maids}. Give either one slot ({@code startAt}) or a repeating slot
 * ({@code daysOfWeek} + {@code startTime} + {@code fromDate} + {@code untilDate}); both need {@code durationMinutes}.
 */
public record SearchMaidsQuery(
        @Schema(example = "Koramangala") @NotBlank String locality,
        @Schema(example = "CLEANING") @NotNull ServiceType serviceType,
        @Schema(description = "One slot: start time with offset (encode + as %2B)", example = "2026-12-09T10:00:00+05:30")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime startAt,
        @Schema(example = "60") @NotNull @Positive Integer durationMinutes,
        @Schema(description = "Repeating slot: weekdays, comma-separated", example = "MONDAY,WEDNESDAY")
        List<DayOfWeek> daysOfWeek,
        @Schema(description = "Repeating slot: start time each day", type = "string", example = "09:00")
        @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
        @Schema(description = "Repeating slot: first date", example = "2026-12-07")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @Schema(description = "Repeating slot: last date", example = "2026-12-30")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate untilDate,
        @Schema(example = "4") @DecimalMin("0.0") @DecimalMax("5.0") Double minRating,
        @Schema(description = "Minimum hourly rate in rupees") @Pattern(regexp = "\\d+(\\.\\d{1,2})?") String minPrice,
        @Schema(description = "Maximum hourly rate in rupees") @Pattern(regexp = "\\d+(\\.\\d{1,2})?") String maxPrice,
        @Schema(description = "The maid must have all of these, comma-separated") Set<String> skills,
        Gender gender) {

    MaidSearchCriteria toCriteria(ZoneId zone) {
        return new MaidSearchCriteria(new Locality(locality), serviceType, slots(zone), minRating,
                minPrice == null ? null : Money.ofRupees(minPrice),
                maxPrice == null ? null : Money.ofRupees(maxPrice),
                skills, gender);
    }

    private List<TimeRange> slots(ZoneId zone) {
        boolean single = startAt != null;
        boolean repeating = daysOfWeek != null || startTime != null || fromDate != null || untilDate != null;
        if (single == repeating) {
            throw new IllegalArgumentException(
                    "give either startAt, or daysOfWeek + startTime + fromDate + untilDate, but not both");
        }
        Duration duration = Duration.ofMinutes(durationMinutes);
        if (single) {
            return List.of(TimeRange.of(startAt.toInstant(), duration));
        }
        if (daysOfWeek == null || daysOfWeek.isEmpty() || startTime == null || fromDate == null || untilDate == null) {
            throw new IllegalArgumentException("a repeating slot needs daysOfWeek, startTime, fromDate and untilDate");
        }
        return new RecurrenceRule(EnumSet.copyOf(daysOfWeek), startTime, duration, fromDate, untilDate).expand(zone);
    }
}

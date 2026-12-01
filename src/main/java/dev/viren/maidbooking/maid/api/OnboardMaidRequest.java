package dev.viren.maidbooking.maid.api;

import dev.viren.maidbooking.common.money.Money;
import dev.viren.maidbooking.common.time.LocalTimeRange;
import dev.viren.maidbooking.maid.AvailabilityWindow;
import dev.viren.maidbooking.maid.Gender;
import dev.viren.maidbooking.maid.Locality;
import dev.viren.maidbooking.maid.MaidRegistration;
import dev.viren.maidbooking.maid.Rating;
import dev.viren.maidbooking.maid.ServiceType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record OnboardMaidRequest(
        @Schema(example = "Asha") @NotBlank String name,
        @Schema(example = "FEMALE") @NotNull Gender gender,
        @Schema(example = "Koramangala") @NotBlank String locality,
        @Schema(example = "4.6") @NotNull @DecimalMin("0.0") @DecimalMax("5.0") Double rating,
        @Schema(example = "[\"deep-cleaning\"]") Set<@NotBlank String> skills,
        @NotEmpty List<@Valid @NotNull ServiceRate> services,
        @NotEmpty List<@Valid @NotNull Window> availability) {

    public record ServiceRate(
            @Schema(example = "CLEANING") @NotNull ServiceType serviceType,
            @Schema(example = "300.00", description = "Rupees per hour")
            @NotBlank @Pattern(regexp = "\\d+(\\.\\d{1,2})?", message = "must be rupees with at most 2 decimals")
            String hourlyRate) {
    }

    public record Window(
            @Schema(example = "MONDAY") @NotNull DayOfWeek day,
            @Schema(type = "string", example = "08:00") @NotNull LocalTime from,
            @Schema(type = "string", example = "14:00") @NotNull LocalTime to) {
    }

    MaidRegistration toRegistration() {
        Map<ServiceType, Money> rates = new EnumMap<>(ServiceType.class);
        for (ServiceRate service : services) {
            if (rates.put(service.serviceType(), Money.ofRupees(service.hourlyRate())) != null) {
                throw new IllegalArgumentException("service " + service.serviceType() + " is listed twice");
            }
        }
        List<AvailabilityWindow> windows = availability.stream()
                .map(window -> new AvailabilityWindow(window.day(), new LocalTimeRange(window.from(), window.to())))
                .toList();
        return new MaidRegistration(name, gender, new Locality(locality), new Rating(rating),
                skills == null ? Set.of() : skills, rates, windows);
    }
}

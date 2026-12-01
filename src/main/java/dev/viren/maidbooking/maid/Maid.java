package dev.viren.maidbooking.maid;

import dev.viren.maidbooking.common.error.DomainException;
import dev.viren.maidbooking.common.money.Money;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * A maid's profile. Immutable: nothing in the brief edits a profile after onboarding.
 * What she is booked for lives in her {@code MaidSchedule}, not here.
 */
public record Maid(
        String id,
        String name,
        Gender gender,
        Locality locality,
        Rating rating,
        Set<String> skills,
        Map<ServiceType, Money> hourlyRates,
        WeeklyAvailability availability) {

    public Maid {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(gender, "gender");
        Objects.requireNonNull(locality, "locality");
        Objects.requireNonNull(rating, "rating");
        Objects.requireNonNull(availability, "availability");
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        if (hourlyRates == null || hourlyRates.isEmpty()) {
            throw new IllegalArgumentException("a maid must offer at least one service");
        }
        if (hourlyRates.values().stream().anyMatch(rate -> rate.paise() == 0)) {
            throw new IllegalArgumentException("hourly rates must be greater than zero");
        }
        skills = skills == null ? Set.of() : Set.copyOf(skills);
        hourlyRates = Map.copyOf(hourlyRates);
    }

    public boolean offers(ServiceType service) {
        return hourlyRates.containsKey(service);
    }

    public Money hourlyRate(ServiceType service) {
        Money rate = hourlyRates.get(service);
        if (rate == null) {
            throw DomainException.validation("Maid " + id + " does not offer " + service);
        }
        return rate;
    }
}

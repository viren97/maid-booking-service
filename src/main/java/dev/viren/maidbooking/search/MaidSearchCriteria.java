package dev.viren.maidbooking.search;

import dev.viren.maidbooking.common.money.Money;
import dev.viren.maidbooking.common.time.TimeRange;
import dev.viren.maidbooking.maid.Gender;
import dev.viren.maidbooking.maid.Locality;
import dev.viren.maidbooking.maid.ServiceType;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * What a customer is looking for. {@code locality}, {@code serviceType} and {@code slots} are required; the rest are
 * optional filters ({@code null} means "don't filter on this").
 */
public record MaidSearchCriteria(
        Locality locality,
        ServiceType serviceType,
        List<TimeRange> slots,
        Double minRating,
        Money minPrice,
        Money maxPrice,
        Set<String> skills,
        Gender gender) {

    public MaidSearchCriteria {
        Objects.requireNonNull(locality, "locality");
        Objects.requireNonNull(serviceType, "serviceType");
        if (slots == null || slots.isEmpty()) {
            throw new IllegalArgumentException("at least one slot is required");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new IllegalArgumentException("minPrice must not be above maxPrice");
        }
        slots = List.copyOf(slots);
        skills = skills == null ? Set.of() : Set.copyOf(skills);
    }
}

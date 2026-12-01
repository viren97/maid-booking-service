package dev.viren.maidbooking.maid;

import dev.viren.maidbooking.common.money.Money;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Everything needed to onboard a maid; the service assigns the id. */
public record MaidRegistration(
        String name,
        Gender gender,
        Locality locality,
        Rating rating,
        Set<String> skills,
        Map<ServiceType, Money> hourlyRates,
        List<AvailabilityWindow> availability) {
}

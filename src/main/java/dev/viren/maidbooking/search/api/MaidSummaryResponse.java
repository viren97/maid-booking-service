package dev.viren.maidbooking.search.api;

import dev.viren.maidbooking.maid.Gender;
import dev.viren.maidbooking.maid.Maid;
import dev.viren.maidbooking.maid.ServiceType;
import java.util.Set;
import java.util.TreeSet;

/** A search hit, with the hourly rate for the service that was searched for. */
public record MaidSummaryResponse(
        String id,
        String name,
        String locality,
        double rating,
        Gender gender,
        Set<String> skills,
        String hourlyRate) {

    static MaidSummaryResponse from(Maid maid, ServiceType service) {
        return new MaidSummaryResponse(maid.id(), maid.name(), maid.locality().name(), maid.rating().value(),
                maid.gender(), new TreeSet<>(maid.skills()), maid.hourlyRate(service).toRupees());
    }
}

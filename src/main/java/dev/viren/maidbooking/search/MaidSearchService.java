package dev.viren.maidbooking.search;

import dev.viren.maidbooking.maid.Maid;
import dev.viren.maidbooking.maid.MaidRepository;
import dev.viren.maidbooking.schedule.AvailabilityService;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Cheapest checks first: the locality index narrows the candidates, then the service and every {@link MaidFilter},
 * and the availability check (hours + schedule lock) runs last on what is left. Best-rated first.
 */
@Service
public class MaidSearchService {

    private final MaidRepository maids;
    private final List<MaidFilter> filters;
    private final AvailabilityService availability;

    public MaidSearchService(MaidRepository maids, List<MaidFilter> filters, AvailabilityService availability) {
        this.maids = maids;
        this.filters = List.copyOf(filters);
        this.availability = availability;
    }

    public List<Maid> search(MaidSearchCriteria criteria) {
        return maids.findByLocality(criteria.locality()).stream()
                .filter(maid -> maid.offers(criteria.serviceType()))
                .filter(maid -> filters.stream().allMatch(filter -> filter.matches(maid, criteria)))
                .filter(maid -> availability.isAvailable(maid, criteria.slots()))
                .sorted(Comparator.comparing(Maid::rating).reversed().thenComparing(Maid::name))
                .toList();
    }
}

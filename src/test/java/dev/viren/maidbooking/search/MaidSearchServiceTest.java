package dev.viren.maidbooking.search;

import static dev.viren.maidbooking.support.TestData.MONDAY;
import static dev.viren.maidbooking.support.TestData.maid;
import static dev.viren.maidbooking.support.TestData.visit;
import static org.assertj.core.api.Assertions.assertThat;

import dev.viren.maidbooking.common.time.TimeRange;
import dev.viren.maidbooking.config.AppProperties;
import dev.viren.maidbooking.maid.Gender;
import dev.viren.maidbooking.maid.InMemoryMaidRepository;
import dev.viren.maidbooking.maid.Locality;
import dev.viren.maidbooking.maid.Maid;
import dev.viren.maidbooking.maid.ServiceType;
import dev.viren.maidbooking.schedule.AvailabilityService;
import dev.viren.maidbooking.schedule.InMemoryMaidScheduleRepository;
import dev.viren.maidbooking.schedule.Reservation;
import dev.viren.maidbooking.search.filter.GenderFilter;
import dev.viren.maidbooking.search.filter.PriceRangeFilter;
import dev.viren.maidbooking.search.filter.RatingFilter;
import dev.viren.maidbooking.search.filter.SkillsFilter;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MaidSearchServiceTest {

    private final InMemoryMaidRepository maids = new InMemoryMaidRepository();
    private final AvailabilityService availability =
            new AvailabilityService(new InMemoryMaidScheduleRepository(), new AppProperties("Asia/Kolkata"));
    private final MaidSearchService search = new MaidSearchService(maids,
            List.of(new RatingFilter(), new PriceRangeFilter(), new SkillsFilter(), new GenderFilter()), availability);

    private static MaidSearchCriteria cleaning(String locality, List<TimeRange> slots, Double minRating) {
        return new MaidSearchCriteria(new Locality(locality), ServiceType.CLEANING, slots, minRating, null, null, null, null);
    }

    @Test
    void search_returnsOnlyMaidsInTheLocality_bestRatedFirst() {
        maids.save(maid("good", "koramangala", 4.2, Gender.FEMALE, Set.of(), "300.00"));
        maids.save(maid("best", "koramangala", 4.9, Gender.FEMALE, Set.of(), "300.00"));
        maids.save(maid("elsewhere", "indiranagar", 5.0, Gender.FEMALE, Set.of(), "300.00"));

        List<Maid> found = search.search(cleaning("Koramangala", List.of(visit(MONDAY, "09:00", "10:00")), null));

        assertThat(found).extracting(Maid::id).containsExactly("best", "good");
    }

    @Test
    void search_appliesFilters() {
        maids.save(maid("low", "koramangala", 3.0, Gender.FEMALE, Set.of(), "300.00"));
        maids.save(maid("high", "koramangala", 4.5, Gender.FEMALE, Set.of(), "300.00"));

        List<Maid> found = search.search(cleaning("koramangala", List.of(visit(MONDAY, "09:00", "10:00")), 4.0));

        assertThat(found).extracting(Maid::id).containsExactly("high");
    }

    @Test
    void search_excludesMaidAlreadyBookedForTheSlot() {
        Maid busy = maids.save(maid("busy"));
        maids.save(maid("free"));
        availability.reserve(busy, List.of(new Reservation("o1", visit(MONDAY, "09:00", "11:00"))));

        List<Maid> found = search.search(cleaning("koramangala", List.of(visit(MONDAY, "10:00", "11:00")), null));

        assertThat(found).extracting(Maid::id).containsExactly("free");
    }

    @Test
    void search_repeatingSlot_excludesMaidBusyOnAnyOneDate() {
        Maid busy = maids.save(maid("busy"));
        maids.save(maid("free"));
        availability.reserve(busy, List.of(new Reservation("o1", visit(MONDAY.plusWeeks(2), "09:00", "10:00"))));
        List<TimeRange> threeMondays = List.of(visit(MONDAY, "09:00", "10:00"),
                visit(MONDAY.plusWeeks(1), "09:00", "10:00"), visit(MONDAY.plusWeeks(2), "09:00", "10:00"));

        assertThat(search.search(cleaning("koramangala", threeMondays, null))).extracting(Maid::id).containsExactly("free");
    }

    @Test
    void search_outsideEveryonesHours_returnsEmpty() {
        maids.save(maid("asha"));   // Mon–Sat 08:00–14:00

        assertThat(search.search(cleaning("koramangala", List.of(visit(MONDAY, "18:00", "19:00")), null))).isEmpty();
    }
}

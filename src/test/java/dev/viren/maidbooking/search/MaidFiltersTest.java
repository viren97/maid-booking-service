package dev.viren.maidbooking.search;

import static dev.viren.maidbooking.support.TestData.MONDAY;
import static dev.viren.maidbooking.support.TestData.maid;
import static dev.viren.maidbooking.support.TestData.visit;
import static org.assertj.core.api.Assertions.assertThat;

import dev.viren.maidbooking.common.money.Money;
import dev.viren.maidbooking.maid.Gender;
import dev.viren.maidbooking.maid.Locality;
import dev.viren.maidbooking.maid.Maid;
import dev.viren.maidbooking.maid.ServiceType;
import dev.viren.maidbooking.search.filter.GenderFilter;
import dev.viren.maidbooking.search.filter.PriceRangeFilter;
import dev.viren.maidbooking.search.filter.RatingFilter;
import dev.viren.maidbooking.search.filter.SkillsFilter;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class MaidFiltersTest {

    /** Rated 4.6, female, skill "deep-cleaning", cleaning at ₹300/h. */
    private final Maid asha = maid("asha");

    private static MaidSearchCriteria criteria(Double minRating, String minPrice, String maxPrice, Set<String> skills, Gender gender) {
        return new MaidSearchCriteria(new Locality("koramangala"), ServiceType.CLEANING,
                List.of(visit(MONDAY, "09:00", "10:00")), minRating,
                minPrice == null ? null : Money.ofRupees(minPrice), maxPrice == null ? null : Money.ofRupees(maxPrice),
                skills, gender);
    }

    private static MaidSearchCriteria none() {
        return criteria(null, null, null, null, null);
    }

    @Nested
    class Rating {
        private final RatingFilter filter = new RatingFilter();

        @Test
        void notSet_matches() {
            assertThat(filter.matches(asha, none())).isTrue();
        }

        @Test
        void ratingEqualToMinimum_matches() {
            assertThat(filter.matches(asha, criteria(4.6, null, null, null, null))).isTrue();
        }

        @Test
        void ratingBelowMinimum_doesNotMatch() {
            assertThat(filter.matches(asha, criteria(4.7, null, null, null, null))).isFalse();
        }
    }

    @Nested
    class PriceRange {
        private final PriceRangeFilter filter = new PriceRangeFilter();

        @Test
        void notSet_matches() {
            assertThat(filter.matches(asha, none())).isTrue();
        }

        @Test
        void rateOnBothBounds_matches() {
            assertThat(filter.matches(asha, criteria(null, "300.00", "300.00", null, null))).isTrue();
        }

        @Test
        void rateAboveMaximum_doesNotMatch() {
            assertThat(filter.matches(asha, criteria(null, null, "299.99", null, null))).isFalse();
        }

        @Test
        void rateBelowMinimum_doesNotMatch() {
            assertThat(filter.matches(asha, criteria(null, "300.01", null, null, null))).isFalse();
        }
    }

    @Nested
    class Skills {
        private final SkillsFilter filter = new SkillsFilter();

        @Test
        void hasSkillInDifferentCase_matches() {
            assertThat(filter.matches(asha, criteria(null, null, null, Set.of("Deep-Cleaning"), null))).isTrue();
        }

        @Test
        void missingOneOfTheSkills_doesNotMatch() {
            assertThat(filter.matches(asha, criteria(null, null, null, Set.of("deep-cleaning", "baby-care"), null))).isFalse();
        }
    }

    @Nested
    class GenderPreference {
        private final GenderFilter filter = new GenderFilter();

        @Test
        void sameGender_matches() {
            assertThat(filter.matches(asha, criteria(null, null, null, null, Gender.FEMALE))).isTrue();
        }

        @Test
        void otherGender_doesNotMatch() {
            assertThat(filter.matches(asha, criteria(null, null, null, null, Gender.MALE))).isFalse();
        }
    }
}

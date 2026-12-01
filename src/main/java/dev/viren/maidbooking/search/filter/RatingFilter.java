package dev.viren.maidbooking.search.filter;

import dev.viren.maidbooking.maid.Maid;
import dev.viren.maidbooking.search.MaidFilter;
import dev.viren.maidbooking.search.MaidSearchCriteria;
import org.springframework.stereotype.Component;

@Component
public class RatingFilter implements MaidFilter {

    @Override
    public boolean matches(Maid maid, MaidSearchCriteria criteria) {
        return criteria.minRating() == null || maid.rating().value() >= criteria.minRating();
    }
}

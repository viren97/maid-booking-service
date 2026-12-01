package dev.viren.maidbooking.search.filter;

import dev.viren.maidbooking.common.money.Money;
import dev.viren.maidbooking.maid.Maid;
import dev.viren.maidbooking.search.MaidFilter;
import dev.viren.maidbooking.search.MaidSearchCriteria;
import org.springframework.stereotype.Component;

/** Compares the maid's hourly rate for the requested service with the min/max price (both inclusive). */
@Component
public class PriceRangeFilter implements MaidFilter {

    @Override
    public boolean matches(Maid maid, MaidSearchCriteria criteria) {
        if (criteria.minPrice() == null && criteria.maxPrice() == null) {
            return true;
        }
        Money rate = maid.hourlyRate(criteria.serviceType());
        return (criteria.minPrice() == null || rate.compareTo(criteria.minPrice()) >= 0)
                && (criteria.maxPrice() == null || rate.compareTo(criteria.maxPrice()) <= 0);
    }
}

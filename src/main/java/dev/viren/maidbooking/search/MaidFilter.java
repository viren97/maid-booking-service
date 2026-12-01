package dev.viren.maidbooking.search;

import dev.viren.maidbooking.maid.Maid;

/**
 * One optional search filter (specification pattern). Every {@code @Component} implementation is applied
 * automatically, so a new filter is a new class: the search service does not change.
 * A filter whose criterion is not set must return {@code true}.
 */
public interface MaidFilter {

    boolean matches(Maid maid, MaidSearchCriteria criteria);
}

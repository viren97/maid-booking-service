package dev.viren.maidbooking.search.filter;

import dev.viren.maidbooking.maid.Maid;
import dev.viren.maidbooking.search.MaidFilter;
import dev.viren.maidbooking.search.MaidSearchCriteria;
import java.util.Locale;
import org.springframework.stereotype.Component;

/** The maid must have every requested skill (case-insensitive). */
@Component
public class SkillsFilter implements MaidFilter {

    @Override
    public boolean matches(Maid maid, MaidSearchCriteria criteria) {
        return criteria.skills().stream()
                .allMatch(wanted -> maid.skills().stream().anyMatch(skill -> normalise(skill).equals(normalise(wanted))));
    }

    private static String normalise(String skill) {
        return skill.trim().toLowerCase(Locale.ROOT);
    }
}

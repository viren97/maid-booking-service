package dev.viren.maidbooking.maid;

import dev.viren.maidbooking.common.time.LocalTimeRange;
import dev.viren.maidbooking.common.time.TimeRange;
import java.time.DayOfWeek;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * A maid's working hours for each weekday.
 *
 * <p>{@code EnumMap<DayOfWeek, List<LocalTimeRange>>}: one array slot per weekday, so the lookup for a visit is
 * direct. Touching or overlapping windows are merged on creation (08–10 and 10–12 become 08–12), so a visit from
 * 09:00 to 11:00 fits. Alternative: a {@code Map<LocalDate, …>} of overrides on top, for leave or one-off changes.
 */
public final class WeeklyAvailability {

    private final Map<DayOfWeek, List<LocalTimeRange>> windowsByDay;

    public WeeklyAvailability(Collection<AvailabilityWindow> windows) {
        if (windows.isEmpty()) {
            throw new IllegalArgumentException("at least one availability window is required");
        }
        Map<DayOfWeek, List<LocalTimeRange>> grouped = new EnumMap<>(DayOfWeek.class);
        for (AvailabilityWindow window : windows) {
            grouped.computeIfAbsent(window.day(), day -> new ArrayList<>()).add(window.hours());
        }
        Map<DayOfWeek, List<LocalTimeRange>> merged = new EnumMap<>(DayOfWeek.class);
        grouped.forEach((day, ranges) -> merged.put(day, merge(ranges)));
        this.windowsByDay = merged;
    }

    /** True if the whole visit falls inside one working window on its day (in {@code zone}). */
    public boolean covers(TimeRange visit, ZoneId zone) {
        ZonedDateTime start = visit.start().atZone(zone);
        ZonedDateTime end = visit.end().atZone(zone);
        if (!start.toLocalDate().equals(end.toLocalDate())) {
            return false;   // visits never cross midnight
        }
        return windowsByDay.getOrDefault(start.getDayOfWeek(), List.of()).stream()
                .anyMatch(window -> window.contains(start.toLocalTime(), end.toLocalTime()));
    }

    public List<AvailabilityWindow> windows() {
        List<AvailabilityWindow> all = new ArrayList<>();
        windowsByDay.forEach((day, ranges) -> ranges.forEach(range -> all.add(new AvailabilityWindow(day, range))));
        return all;
    }

    private static List<LocalTimeRange> merge(List<LocalTimeRange> ranges) {
        List<LocalTimeRange> sorted = new ArrayList<>(ranges);
        sorted.sort(Comparator.comparing(LocalTimeRange::from));
        List<LocalTimeRange> merged = new ArrayList<>();
        LocalTimeRange current = sorted.get(0);
        for (LocalTimeRange next : sorted.subList(1, sorted.size())) {
            if (!next.from().isAfter(current.to())) {
                current = new LocalTimeRange(current.from(), next.to().isAfter(current.to()) ? next.to() : current.to());
            } else {
                merged.add(current);
                current = next;
            }
        }
        merged.add(current);
        return List.copyOf(merged);
    }
}

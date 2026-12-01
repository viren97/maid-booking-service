package dev.viren.maidbooking.support;

import dev.viren.maidbooking.common.money.Money;
import dev.viren.maidbooking.common.time.LocalTimeRange;
import dev.viren.maidbooking.common.time.TimeRange;
import dev.viren.maidbooking.maid.AvailabilityWindow;
import dev.viren.maidbooking.maid.Gender;
import dev.viren.maidbooking.maid.Locality;
import dev.viren.maidbooking.maid.Maid;
import dev.viren.maidbooking.maid.Rating;
import dev.viren.maidbooking.maid.ServiceType;
import dev.viren.maidbooking.maid.WeeklyAvailability;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Shared fixtures: one zone, one maid working Monday to Saturday 08:00–14:00. */
public final class TestData {

    public static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    /** A Monday. */
    public static final LocalDate MONDAY = LocalDate.of(2026, 12, 7);

    private TestData() {
    }

    public static List<AvailabilityWindow> mondayToSaturday(String from, String to) {
        LocalTimeRange hours = new LocalTimeRange(LocalTime.parse(from), LocalTime.parse(to));
        return Arrays.stream(DayOfWeek.values())
                .filter(day -> day != DayOfWeek.SUNDAY)
                .map(day -> new AvailabilityWindow(day, hours))
                .toList();
    }

    public static Maid maid(String id) {
        return maid(id, "koramangala", 4.6, Gender.FEMALE, Set.of("deep-cleaning"), "300.00");
    }

    public static Maid maid(String id, String locality, double rating, Gender gender, Set<String> skills, String cleaningRate) {
        return new Maid(id, "Maid " + id, gender, new Locality(locality), new Rating(rating), skills,
                Map.of(ServiceType.CLEANING, Money.ofRupees(cleaningRate), ServiceType.COOKING, Money.ofRupees("400.00")),
                new WeeklyAvailability(mondayToSaturday("08:00", "14:00")));
    }

    /** A visit on {@code date} from {@code from} to {@code to}, IST. */
    public static TimeRange visit(LocalDate date, String from, String to) {
        return new TimeRange(date.atTime(LocalTime.parse(from)).atZone(IST).toInstant(),
                date.atTime(LocalTime.parse(to)).atZone(IST).toInstant());
    }
}

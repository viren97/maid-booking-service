package dev.viren.maidbooking.maid.api;

import com.fasterxml.jackson.annotation.JsonFormat;
import dev.viren.maidbooking.maid.Gender;
import dev.viren.maidbooking.maid.Maid;
import dev.viren.maidbooking.maid.ServiceType;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public record MaidResponse(
        String id,
        String name,
        Gender gender,
        String locality,
        double rating,
        Set<String> skills,
        List<Service> services,
        List<Window> availability) {

    public record Service(ServiceType serviceType, String hourlyRate) {
    }

    public record Window(
            DayOfWeek day,
            @JsonFormat(pattern = "HH:mm") LocalTime from,
            @JsonFormat(pattern = "HH:mm") LocalTime to) {
    }

    public static MaidResponse from(Maid maid) {
        List<Service> services = maid.hourlyRates().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new Service(entry.getKey(), entry.getValue().toRupees()))
                .toList();
        List<Window> windows = maid.availability().windows().stream()
                .map(window -> new Window(window.day(), window.hours().from(), window.hours().to()))
                .sorted(Comparator.comparing(Window::day).thenComparing(Window::from))
                .toList();
        return new MaidResponse(maid.id(), maid.name(), maid.gender(), maid.locality().name(),
                maid.rating().value(), new TreeSet<>(maid.skills()), services, windows);
    }
}

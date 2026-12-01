package dev.viren.maidbooking.schedule;

import dev.viren.maidbooking.common.error.SlotUnavailableException;
import dev.viren.maidbooking.common.time.TimeRange;
import dev.viren.maidbooking.config.AppProperties;
import dev.viren.maidbooking.maid.Maid;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * A maid is available for a visit when it falls inside her weekly hours <b>and</b> doesn't clash with a booked visit.
 * Search uses {@link #isAvailable}; booking uses {@link #reserve}, which checks and reserves in one step.
 */
@Service
public class AvailabilityService {

    private final MaidScheduleRepository schedules;
    private final ZoneId zone;

    public AvailabilityService(MaidScheduleRepository schedules, AppProperties properties) {
        this.schedules = schedules;
        this.zone = properties.zoneId();
    }

    public boolean isAvailable(Maid maid, List<TimeRange> ranges) {
        return outsideWorkingHours(maid, ranges).isEmpty() && schedules.forMaid(maid.id()).conflicts(ranges).isEmpty();
    }

    /** Reserves all visits or none; the 409 lists every visit that can't be taken. */
    public void reserve(Maid maid, List<Reservation> reservations) {
        List<TimeRange> outside = outsideWorkingHours(maid, reservations.stream().map(Reservation::range).toList());
        if (!outside.isEmpty()) {
            throw new SlotUnavailableException(maid.id(), outside);
        }
        schedules.forMaid(maid.id()).reserveAll(reservations);
    }

    public void release(String maidId, Reservation reservation) {
        schedules.forMaid(maidId).release(reservation);
    }

    private List<TimeRange> outsideWorkingHours(Maid maid, List<TimeRange> ranges) {
        List<TimeRange> outside = new ArrayList<>();
        for (TimeRange range : ranges) {
            if (!maid.availability().covers(range, zone)) {
                outside.add(range);
            }
        }
        return outside;
    }
}

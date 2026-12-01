package dev.viren.maidbooking.schedule;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/** {@code computeIfAbsent} guarantees exactly one schedule (and so one lock) per maid, even under concurrent calls. */
@Repository
public class InMemoryMaidScheduleRepository implements MaidScheduleRepository {

    private final Map<String, MaidSchedule> schedules = new ConcurrentHashMap<>();

    @Override
    public MaidSchedule forMaid(String maidId) {
        return schedules.computeIfAbsent(maidId, MaidSchedule::new);
    }
}

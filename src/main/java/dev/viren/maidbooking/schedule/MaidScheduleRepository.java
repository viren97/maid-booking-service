package dev.viren.maidbooking.schedule;

public interface MaidScheduleRepository {

    /** The schedule for this maid, created empty on first use. */
    MaidSchedule forMaid(String maidId);
}

package dev.viren.maidbooking.common.error;

import dev.viren.maidbooking.common.time.TimeRange;
import java.util.List;

/** The maid cannot take one or more of the requested visits; {@link #conflicts()} lists which. */
public class SlotUnavailableException extends DomainException {

    private final List<TimeRange> conflicts;

    public SlotUnavailableException(String maidId, List<TimeRange> conflicts) {
        super(ErrorCode.SLOT_UNAVAILABLE,
                "Maid " + maidId + " is not available for " + conflicts.size() + " of the requested visits");
        this.conflicts = List.copyOf(conflicts);
    }

    public List<TimeRange> conflicts() {
        return conflicts;
    }
}

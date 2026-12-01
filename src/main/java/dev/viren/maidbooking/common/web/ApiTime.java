package dev.viren.maidbooking.common.web;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;

/** The API speaks ISO-8601 with an offset ({@code 2026-12-07T09:00:00+05:30}); the domain uses {@link Instant}. */
public final class ApiTime {

    private ApiTime() {
    }

    public static OffsetDateTime toOffset(Instant instant, ZoneId zone) {
        return instant.atZone(zone).toOffsetDateTime();
    }
}

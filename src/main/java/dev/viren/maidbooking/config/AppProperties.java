package dev.viren.maidbooking.config;

import java.time.ZoneId;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** {@code app.zone}: the single time zone the service works in (weekly hours, recurring dates). */
@ConfigurationProperties("app")
public record AppProperties(String zone) {

    public AppProperties {
        zone = zone == null ? "Asia/Kolkata" : zone;
    }

    public ZoneId zoneId() {
        return ZoneId.of(zone);
    }
}

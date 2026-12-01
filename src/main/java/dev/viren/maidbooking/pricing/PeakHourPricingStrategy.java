package dev.viren.maidbooking.pricing;

import dev.viren.maidbooking.common.money.Money;
import dev.viren.maidbooking.common.time.TimeRange;
import dev.viren.maidbooking.config.AppProperties;
import dev.viren.maidbooking.maid.Maid;
import dev.viren.maidbooking.maid.ServiceType;
import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Dynamic pricing example: the standard price, plus a surcharge on the minutes that fall inside the daily peak window.
 * A 08:00–11:00 visit with a 07:00–10:00 peak pays the surcharge on 2 of its 3 hours.
 */
@Component
@ConditionalOnProperty(prefix = "app.pricing", name = "strategy", havingValue = "peak")
public class PeakHourPricingStrategy implements PricingStrategy {

    private final PricingProperties properties;
    private final ZoneId zone;
    private final StandardPricingStrategy standard = new StandardPricingStrategy();

    public PeakHourPricingStrategy(PricingProperties properties, AppProperties appProperties) {
        this.properties = properties;
        this.zone = appProperties.zoneId();
    }

    @Override
    public Money price(Maid maid, ServiceType service, TimeRange visit) {
        Duration peak = peakOverlap(visit);
        Money surcharge = maid.hourlyRate(service).forDuration(peak).percent(properties.peakSurchargePercent());
        return standard.price(maid, service, visit).plus(surcharge);
    }

    private Duration peakOverlap(TimeRange visit) {
        ZonedDateTime start = visit.start().atZone(zone);
        ZonedDateTime end = visit.end().atZone(zone);
        LocalTime from = max(start.toLocalTime(), properties.peakStart());
        LocalTime to = min(end.toLocalTime(), properties.peakEnd());
        return from.isBefore(to) ? Duration.between(from, to) : Duration.ZERO;
    }

    private static LocalTime max(LocalTime a, LocalTime b) {
        return a.isAfter(b) ? a : b;
    }

    private static LocalTime min(LocalTime a, LocalTime b) {
        return a.isBefore(b) ? a : b;
    }
}

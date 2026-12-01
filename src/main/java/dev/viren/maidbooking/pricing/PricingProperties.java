package dev.viren.maidbooking.pricing;

import java.time.LocalTime;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** {@code app.pricing.*}: which strategy is active, and the peak window used by {@link PeakHourPricingStrategy}. */
@ConfigurationProperties("app.pricing")
public record PricingProperties(String strategy, LocalTime peakStart, LocalTime peakEnd, int peakSurchargePercent) {

    public PricingProperties {
        strategy = strategy == null ? "standard" : strategy;
        peakStart = peakStart == null ? LocalTime.of(7, 0) : peakStart;
        peakEnd = peakEnd == null ? LocalTime.of(10, 0) : peakEnd;
        if (!peakStart.isBefore(peakEnd)) {
            throw new IllegalArgumentException("app.pricing.peak-start must be before peak-end");
        }
        if (peakSurchargePercent < 0) {
            throw new IllegalArgumentException("app.pricing.peak-surcharge-percent must not be negative");
        }
    }
}

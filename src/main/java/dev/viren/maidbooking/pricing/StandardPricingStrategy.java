package dev.viren.maidbooking.pricing;

import dev.viren.maidbooking.common.money.Money;
import dev.viren.maidbooking.common.time.TimeRange;
import dev.viren.maidbooking.maid.Maid;
import dev.viren.maidbooking.maid.ServiceType;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** The maid's hourly rate for the service × the visit length. The default. */
@Component
@ConditionalOnProperty(prefix = "app.pricing", name = "strategy", havingValue = "standard", matchIfMissing = true)
public class StandardPricingStrategy implements PricingStrategy {

    @Override
    public Money price(Maid maid, ServiceType service, TimeRange visit) {
        return maid.hourlyRate(service).forDuration(visit.duration());
    }
}

package dev.viren.maidbooking.pricing;

import dev.viren.maidbooking.common.money.Money;
import dev.viren.maidbooking.common.time.TimeRange;
import dev.viren.maidbooking.maid.Maid;
import dev.viren.maidbooking.maid.ServiceType;

/**
 * Prices one visit. Exactly one implementation is active, chosen by {@code app.pricing.strategy}; a new pricing rule
 * is a new class plus a config value, with no change to booking code.
 */
public interface PricingStrategy {

    Money price(Maid maid, ServiceType service, TimeRange visit);
}

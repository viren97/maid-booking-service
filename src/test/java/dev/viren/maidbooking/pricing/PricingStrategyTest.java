package dev.viren.maidbooking.pricing;

import static dev.viren.maidbooking.support.TestData.MONDAY;
import static dev.viren.maidbooking.support.TestData.maid;
import static dev.viren.maidbooking.support.TestData.visit;
import static org.assertj.core.api.Assertions.assertThat;

import dev.viren.maidbooking.common.money.Money;
import dev.viren.maidbooking.config.AppProperties;
import dev.viren.maidbooking.maid.Maid;
import dev.viren.maidbooking.maid.ServiceType;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PricingStrategyTest {

    private final Maid asha = maid("asha");   // cleaning ₹300/h, cooking ₹400/h

    @Test
    void standard_twoHoursOfCleaning_isRateTimesDuration() {
        Money price = new StandardPricingStrategy().price(asha, ServiceType.CLEANING, visit(MONDAY, "09:00", "11:00"));

        assertThat(price).isEqualTo(Money.ofRupees("600.00"));
    }

    @Test
    void standard_usesTheRateOfTheBookedService() {
        Money price = new StandardPricingStrategy().price(asha, ServiceType.COOKING, visit(MONDAY, "12:00", "13:30"));

        assertThat(price).isEqualTo(Money.ofRupees("600.00"));
    }

    /** Peak 07:00–10:00 with a 20% surcharge on the peak minutes only. */
    @ParameterizedTest(name = "{0}–{1} costs {2}")
    @CsvSource({
            "08:00, 09:00, 360.00",   // fully in peak: 300 + 20%
            "11:00, 12:00, 300.00",   // no peak minutes
            "09:00, 11:00, 660.00",   // 1 of 2 hours in peak: 600 + 60
            "10:00, 11:00, 300.00"})  // starts exactly when peak ends
    void peak_surchargeOnlyOnPeakMinutes(String from, String to, String expected) {
        PeakHourPricingStrategy peak = new PeakHourPricingStrategy(
                new PricingProperties("peak", LocalTime.of(7, 0), LocalTime.of(10, 0), 20),
                new AppProperties("Asia/Kolkata"));

        assertThat(peak.price(asha, ServiceType.CLEANING, visit(MONDAY, from, to))).isEqualTo(Money.ofRupees(expected));
    }
}

package dev.viren.maidbooking.common.money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;

/**
 * An INR amount held as whole paise, so there is no floating-point or scale drift.
 * Alternative: {@code BigDecimal} with scale 2 — exact too, but every operation needs a scale and rounding mode.
 */
public record Money(long paise) implements Comparable<Money> {

    public static final Money ZERO = new Money(0);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    public Money {
        if (paise < 0) {
            throw new IllegalArgumentException("Money cannot be negative: " + paise);
        }
    }

    /** Parses rupees such as {@code "300.00"} or {@code "300"}; more than two decimals is rejected. */
    public static Money ofRupees(String rupees) {
        BigDecimal value = new BigDecimal(rupees);
        if (value.scale() > 2) {
            throw new IllegalArgumentException("At most 2 decimal places: " + rupees);
        }
        return new Money(value.multiply(HUNDRED).longValueExact());
    }

    public Money plus(Money other) {
        return new Money(Math.addExact(paise, other.paise));
    }

    /** {@code percent} of this amount, rounded half-even to the nearest paisa. */
    public Money percent(int percent) {
        return new Money(divideRounded(BigDecimal.valueOf(paise).multiply(BigDecimal.valueOf(percent)), 100));
    }

    /** Treats this amount as an hourly rate and prices {@code duration}, rounded half-even to the nearest paisa. */
    public Money forDuration(Duration duration) {
        return new Money(divideRounded(BigDecimal.valueOf(paise).multiply(BigDecimal.valueOf(duration.toMinutes())), 60));
    }

    public String toRupees() {
        return BigDecimal.valueOf(paise).divide(HUNDRED).setScale(2, RoundingMode.UNNECESSARY).toPlainString();
    }

    @Override
    public int compareTo(Money other) {
        return Long.compare(paise, other.paise);
    }

    @Override
    public String toString() {
        return "₹" + toRupees();
    }

    private static long divideRounded(BigDecimal numerator, int divisor) {
        return numerator.divide(BigDecimal.valueOf(divisor), 0, RoundingMode.HALF_EVEN).longValueExact();
    }
}

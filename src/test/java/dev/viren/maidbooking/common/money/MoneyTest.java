package dev.viren.maidbooking.common.money;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MoneyTest {

    @ParameterizedTest
    @CsvSource({"300.00, 30000", "300, 30000", "0.5, 50", "12.34, 1234"})
    void ofRupees_validAmount_convertsToPaise(String rupees, long paise) {
        assertThat(Money.ofRupees(rupees).paise()).isEqualTo(paise);
    }

    @Test
    void ofRupees_moreThanTwoDecimals_throws() {
        assertThatThrownBy(() -> Money.ofRupees("1.005")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void constructor_negative_throws() {
        assertThatThrownBy(() -> new Money(-1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void forDuration_twoHoursAtThreeHundred_isSixHundred() {
        assertThat(Money.ofRupees("300.00").forDuration(Duration.ofHours(2))).isEqualTo(Money.ofRupees("600.00"));
    }

    @Test
    void forDuration_fortyMinutesAtHundred_roundsHalfEvenToPaisa() {
        // 10000 paise * 40 / 60 = 6666.67 -> 6667
        assertThat(Money.ofRupees("100.00").forDuration(Duration.ofMinutes(40)).paise()).isEqualTo(6667);
    }

    @Test
    void percent_halfOfSixHundred_isThreeHundred() {
        assertThat(Money.ofRupees("600.00").percent(50)).isEqualTo(Money.ofRupees("300.00"));
    }

    @Test
    void percent_halfOfOnePaisa_roundsHalfEvenToZero() {
        assertThat(new Money(1).percent(50)).isEqualTo(Money.ZERO);
    }

    @Test
    void plus_addsPaise() {
        assertThat(Money.ofRupees("600.00").plus(Money.ofRupees("0.50")).paise()).isEqualTo(60050);
    }

    @Test
    void toRupees_alwaysTwoDecimals() {
        assertThat(new Money(60000).toRupees()).isEqualTo("600.00");
        assertThat(new Money(5).toRupees()).isEqualTo("0.05");
    }
}

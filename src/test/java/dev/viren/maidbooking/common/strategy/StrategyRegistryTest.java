package dev.viren.maidbooking.common.strategy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

class StrategyRegistryTest {

    enum Colour { RED, BLUE }

    record Painter(Colour key) implements Keyed<Colour> {
    }

    @Test
    void get_registeredKey_returnsItsStrategy() {
        Painter red = new Painter(Colour.RED);
        Painter blue = new Painter(Colour.BLUE);

        StrategyRegistry<Colour, Painter> registry = StrategyRegistry.of(Colour.class, List.of(red, blue));

        assertThat(registry.get(Colour.BLUE)).isSameAs(blue);
    }

    @Test
    void of_twoStrategiesForSameKey_failsAtStartup() {
        List<Painter> strategies = List.of(new Painter(Colour.RED), new Painter(Colour.RED), new Painter(Colour.BLUE));

        assertThatThrownBy(() -> StrategyRegistry.of(Colour.class, strategies))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Two strategies for RED");
    }

    @Test
    void of_keyWithoutStrategy_failsAtStartup() {
        assertThatThrownBy(() -> StrategyRegistry.of(Colour.class, List.of(new Painter(Colour.RED))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("[BLUE]");
    }
}

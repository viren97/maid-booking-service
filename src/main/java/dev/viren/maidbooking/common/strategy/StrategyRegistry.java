package dev.viren.maidbooking.common.strategy;

import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Looks up the strategy for an enum key. Built once from the Spring beans that implement the strategy, and fails at
 * startup if two beans claim the same key or a key has no bean, so a missing handler is never a runtime surprise.
 * One generic class serves booking types and payment methods alike.
 */
public final class StrategyRegistry<K extends Enum<K>, S extends Keyed<K>> {

    private final Map<K, S> byKey;

    private StrategyRegistry(Map<K, S> byKey) {
        this.byKey = byKey;
    }

    public static <K extends Enum<K>, S extends Keyed<K>> StrategyRegistry<K, S> of(Class<K> keyType, Collection<S> strategies) {
        Map<K, S> byKey = new EnumMap<>(keyType);
        for (S strategy : strategies) {
            S previous = byKey.put(strategy.key(), strategy);
            if (previous != null) {
                throw new IllegalStateException("Two strategies for " + strategy.key() + ": "
                        + previous.getClass().getSimpleName() + " and " + strategy.getClass().getSimpleName());
            }
        }
        Set<K> missing = EnumSet.allOf(keyType);
        missing.removeAll(byKey.keySet());
        if (!missing.isEmpty()) {
            throw new IllegalStateException("No strategy registered for " + missing);
        }
        return new StrategyRegistry<>(byKey);
    }

    public S get(K key) {
        return byKey.get(key);
    }
}

package dev.viren.maidbooking.common.strategy;

/** A strategy that declares which key (usually an enum value) it handles. */
public interface Keyed<K> {

    K key();
}

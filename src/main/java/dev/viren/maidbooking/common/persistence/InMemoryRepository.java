package dev.viren.maidbooking.common.persistence;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shared storage for the in-memory repositories, so each one only adds its own lookups.
 * A {@link ConcurrentHashMap} gives thread-safe reads and writes; swapping in a database means replacing the
 * repository implementation, not the services that use its interface.
 */
public abstract class InMemoryRepository<T> {

    protected final Map<String, T> store = new ConcurrentHashMap<>();

    protected abstract String idOf(T entity);

    public T save(T entity) {
        store.put(idOf(entity), entity);
        return entity;
    }

    public Optional<T> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    public List<T> findAll() {
        return List.copyOf(store.values());
    }
}

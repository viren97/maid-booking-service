package dev.viren.maidbooking.maid;

import dev.viren.maidbooking.common.persistence.InMemoryRepository;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/**
 * Maids by id, plus a locality index so search starts from the maids in one neighbourhood instead of scanning all.
 * Alternative for radius search: a geohash or quadtree index instead of exact locality.
 */
@Repository
public class InMemoryMaidRepository extends InMemoryRepository<Maid> implements MaidRepository {

    private final Map<Locality, Set<String>> idsByLocality = new ConcurrentHashMap<>();

    @Override
    protected String idOf(Maid maid) {
        return maid.id();
    }

    @Override
    public Maid save(Maid maid) {
        super.save(maid);
        idsByLocality.computeIfAbsent(maid.locality(), locality -> ConcurrentHashMap.newKeySet()).add(maid.id());
        return maid;
    }

    @Override
    public List<Maid> findByLocality(Locality locality) {
        return idsByLocality.getOrDefault(locality, Set.of()).stream()
                .map(store::get)
                .filter(Objects::nonNull)
                .toList();
    }
}

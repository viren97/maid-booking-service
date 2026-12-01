package dev.viren.maidbooking.maid;

import java.util.List;
import java.util.Optional;

public interface MaidRepository {

    Maid save(Maid maid);

    Optional<Maid> findById(String id);

    List<Maid> findByLocality(Locality locality);
}

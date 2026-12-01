package dev.viren.maidbooking.payment;

import java.util.Optional;

public interface RefundRepository {

    Refund save(Refund refund);

    Optional<Refund> findById(String id);
}

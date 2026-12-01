package dev.viren.maidbooking.payment;

import dev.viren.maidbooking.common.persistence.InMemoryRepository;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryRefundRepository extends InMemoryRepository<Refund> implements RefundRepository {

    @Override
    protected String idOf(Refund refund) {
        return refund.id();
    }
}

package dev.viren.maidbooking.payment;

import dev.viren.maidbooking.common.persistence.InMemoryRepository;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryPaymentRepository extends InMemoryRepository<Payment> implements PaymentRepository {

    @Override
    protected String idOf(Payment payment) {
        return payment.id();
    }
}

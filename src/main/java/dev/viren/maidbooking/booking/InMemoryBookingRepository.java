package dev.viren.maidbooking.booking;

import dev.viren.maidbooking.common.persistence.InMemoryRepository;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryBookingRepository extends InMemoryRepository<Booking> implements BookingRepository {

    @Override
    protected String idOf(Booking booking) {
        return booking.id();
    }
}

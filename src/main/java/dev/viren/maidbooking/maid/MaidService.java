package dev.viren.maidbooking.maid;

import dev.viren.maidbooking.common.error.DomainException;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class MaidService {

    private final MaidRepository maids;

    public MaidService(MaidRepository maids) {
        this.maids = maids;
    }

    public Maid onboard(MaidRegistration registration) {
        Maid maid = new Maid(
                UUID.randomUUID().toString(),
                registration.name(),
                registration.gender(),
                registration.locality(),
                registration.rating(),
                registration.skills(),
                registration.hourlyRates(),
                new WeeklyAvailability(registration.availability()));
        return maids.save(maid);
    }

    public Maid get(String id) {
        return maids.findById(id).orElseThrow(() -> DomainException.notFound("Maid", id));
    }
}

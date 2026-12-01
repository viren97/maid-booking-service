package dev.viren.maidbooking.booking;

import dev.viren.maidbooking.common.error.DomainException;
import dev.viren.maidbooking.common.money.Money;
import dev.viren.maidbooking.maid.ServiceType;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * A customer's booking of one maid: one or more dated visits. Instant and scheduled bookings have one visit; a
 * recurring booking has one per date. The three types differ only in how the visits are created
 * ({@code BookingTypeHandler}), so there is one class rather than a subclass per type.
 */
public final class Booking {

    private final String id;
    private final String customerId;
    private final String maidId;
    private final ServiceType serviceType;
    private final BookingType type;
    private final List<Occurrence> occurrences;
    private final Instant createdAt;

    public Booking(String id, String customerId, String maidId, ServiceType serviceType, BookingType type,
                   List<Occurrence> occurrences, Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.customerId = Objects.requireNonNull(customerId, "customerId");
        this.maidId = Objects.requireNonNull(maidId, "maidId");
        this.serviceType = Objects.requireNonNull(serviceType, "serviceType");
        this.type = Objects.requireNonNull(type, "type");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        if (occurrences == null || occurrences.isEmpty()) {
            throw new IllegalArgumentException("a booking needs at least one visit");
        }
        this.occurrences = occurrences.stream().sorted(Comparator.comparing(Occurrence::range)).toList();
    }

    /**
     * All visits cancelled → CANCELLED; every visit that isn't cancelled is confirmed → CONFIRMED;
     * otherwise PENDING_PAYMENT.
     */
    public BookingStatus status() {
        List<Occurrence> active = occurrences.stream()
                .filter(occurrence -> occurrence.status() != OccurrenceStatus.CANCELLED)
                .toList();
        if (active.isEmpty()) {
            return BookingStatus.CANCELLED;
        }
        return active.stream().allMatch(occurrence -> occurrence.status() == OccurrenceStatus.CONFIRMED)
                ? BookingStatus.CONFIRMED
                : BookingStatus.PENDING_PAYMENT;
    }

    /** Sum of every visit's price, including cancelled ones (what was originally booked). */
    public Money totalAmount() {
        return occurrences.stream().map(Occurrence::price).reduce(Money.ZERO, Money::plus);
    }

    public Occurrence occurrence(String occurrenceId) {
        return occurrences.stream()
                .filter(occurrence -> occurrence.id().equals(occurrenceId))
                .findFirst()
                .orElseThrow(() -> DomainException.notFound("Visit", occurrenceId + " of booking " + id));
    }

    public List<Occurrence> occurrencesWithStatus(OccurrenceStatus status) {
        return occurrences.stream().filter(occurrence -> occurrence.status() == status).toList();
    }

    public String id() {
        return id;
    }

    public String customerId() {
        return customerId;
    }

    public String maidId() {
        return maidId;
    }

    public ServiceType serviceType() {
        return serviceType;
    }

    public BookingType type() {
        return type;
    }

    public List<Occurrence> occurrences() {
        return occurrences;
    }

    public Instant createdAt() {
        return createdAt;
    }
}

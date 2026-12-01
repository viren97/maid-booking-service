# Maid Booking Service

Backend for a home-services platform: customers find maids who are free at the time they need, book them
(instant, scheduled or recurring), pay for the booking, and cancel a single visit or a whole series.

**Stack:** Java 17 · Spring Boot 3 · Lombok (getters only, no setters) · in-memory storage behind repository interfaces · JUnit 5

> Docs: [Running & Docker](docs/RUNNING.md) · [API reference + walkthrough](docs/API.md) · [Decision records](docs/adr/) · [Tests](docs/TESTING.md) · Swagger UI at `/swagger-ui.html` when running

## Run it

```bash
./gradlew bootRun            # needs JDK 17+   (or: docker compose up --build)
./gradlew test
```

Then follow the [copy-paste walkthrough](docs/API.md#try-it-end-to-end) (onboard → search → book → pay → cancel), or
open `http://localhost:8080/swagger-ui.html`. Docker, configuration and troubleshooting: [docs/RUNNING.md](docs/RUNNING.md).

## Project layout

Packages are by feature under `dev.viren.maidbooking`; domain classes have no Spring code.

| Package | What's in it | Start reading at |
|---|---|---|
| `booking` | Booking, visits (`Occurrence`), visit states, booking-type handlers, cancellation | `BookingService.create` |
| `schedule` | Per-maid schedule that prevents double-booking; availability check | `MaidSchedule.reserveAll` |
| `payment` | Payments, payment methods, mock gateway, idempotency, refunds | `PaymentService.pay` |
| `maid` / `search` | Maid onboarding; search with pluggable filters | `MaidSearchService.search` |
| `pricing` | Standard and peak-hour pricing | `PricingStrategy` |
| `common` | Value objects (`TimeRange`, `Money`), errors, locks, generic registry and repository | `TimeRange` |

## High-level design

[![Maid Booking Service high-level design](docs/architecture/maid-booking-hld.png)](docs/architecture/maid-booking-hld.png)

*Edit [`maid-booking-hld.excalidraw`](docs/architecture/maid-booking-hld.excalidraw) on
[excalidraw.com](https://excalidraw.com) (Menu → Open), then export a new PNG over `maid-booking-hld.png`.*

## Low-level design (UML)

Every booking is a parent with one or more dated **visits** (`Occurrence`). Instant and scheduled bookings have one
visit; a recurring booking has one per date. Availability, payment and cancellation all work on visits.

```mermaid
classDiagram
    direction LR

    class Maid {
        id
        locality
        rates: ServiceType → Money
        skills
        rating
        gender
    }
    class WeeklyAvailability {
        covers(TimeRange) bool
    }
    class MaidSchedule {
        TreeMap~start, Occurrence~
        lock
        reserveAll(visits)
        release(visit)
    }
    class Booking {
        id
        customerId
        maidId
        type: BookingType
        status() derived
    }
    class Occurrence {
        id
        timeRange
        price: Money
        status
        paymentId
        confirm(paymentId)
        cancel()
    }
    class OccurrenceState {
        <<sealed>>
        Pending
        Confirmed
        Cancelled
    }
    class Payment {
        id
        occurrenceIds
        amount
        method
        status
    }
    class Refund {
        id
        paymentId
        occurrenceId
        amount
    }

    class BookingTypeHandler {
        <<interface>>
        slots(request, clock) List~TimeRange~
    }
    class MaidFilter {
        <<interface>>
        matches(maid, criteria) bool
    }
    class PaymentMethodProcessor {
        <<interface>>
        charge(amount, instrument)
    }
    class PaymentGateway {
        <<interface>>
        charge()
        refund()
    }
    class PricingStrategy {
        <<interface>>
        price(maid, service, range) Money
    }
    class RefundPolicy {
        <<interface>>
        refundFor(visit, now) Money
    }

    Maid *-- WeeklyAvailability
    Maid "1" -- "1" MaidSchedule
    MaidSchedule o-- Occurrence : booked visits
    Booking *-- "1..*" Occurrence
    Occurrence --> OccurrenceState : delegates transitions
    Payment "1" --> "1..*" Occurrence : pays for
    Refund --> Payment

    BookingTypeHandler <|.. InstantBookingHandler
    BookingTypeHandler <|.. ScheduledBookingHandler
    BookingTypeHandler <|.. RecurringBookingHandler
    MaidFilter <|.. RatingFilter
    MaidFilter <|.. PriceRangeFilter
    MaidFilter <|.. SkillsFilter
    MaidFilter <|.. GenderFilter
    PaymentMethodProcessor <|.. CardPaymentProcessor
    PaymentMethodProcessor <|.. UpiPaymentProcessor
    PaymentMethodProcessor <|.. WalletPaymentProcessor
    PaymentGateway <|.. MockPaymentGateway
    PricingStrategy <|.. StandardPricingStrategy
    PricingStrategy <|.. PeakHourPricingStrategy
    RefundPolicy <|.. TieredRefundPolicy
```

### Visit lifecycle

```mermaid
stateDiagram-v2
    [*] --> PENDING_PAYMENT : booked (slot reserved)
    PENDING_PAYMENT --> CONFIRMED : payment succeeded
    PENDING_PAYMENT --> PENDING_PAYMENT : payment failed (retry)
    PENDING_PAYMENT --> CANCELLED : cancelled (no refund)
    CONFIRMED --> CANCELLED : cancelled (refund by policy)
    CANCELLED --> [*]
```

A booking's status is worked out from its visits (all cancelled → `CANCELLED`, every remaining visit confirmed →
`CONFIRMED`, otherwise `PENDING_PAYMENT`), so it can never disagree with them.

### Payment lifecycle

```mermaid
stateDiagram-v2
    [*] --> INITIATED : saved before calling the gateway
    INITIATED --> SUCCEEDED : gateway approved (visits confirmed)
    INITIATED --> FAILED : gateway declined (visits stay pending)
    INITIATED --> INITIATED : gateway didn't answer (502, outcome unknown)
    SUCCEEDED --> [*]
    FAILED --> [*]
```

## Key engineering decisions

| Decision | Why | Alternative considered |
|---|---|---|
| A booking is 1..N visits | Instant, scheduled and recurring share one model; pay or cancel per visit falls out naturally | A `Booking` subclass per type: behaviour differs only at creation, so a handler per type is enough |
| One `MaidSchedule` per maid: `TreeMap` keyed by start + its own lock | Visits never overlap, so only the two neighbours of a new slot can clash (O(log n)); check and reserve happen in one step | Linear list scan; interval tree; a database exclusion constraint on a time range |
| A recurring booking is all-or-nothing | If any date clashes, nothing is booked and the 409 lists the clashing dates | Book the free dates and skip the rest |
| Pay and cancel take a per-booking striped lock (booking lock, then maid lock) | Pay and cancel on the same booking can't interleave; a fixed lock order means no deadlock | Compare-and-set on the visit status |
| Payments are synchronous through a mock gateway | Matches the brief; the gateway sits behind an interface | Async payments over a queue (see below) |
| A payment is saved as `INITIATED` before the gateway is called | An attempt is never lost; if the gateway doesn't answer, it stays `INITIATED` (never assumed failed) and the idempotency key keeps pointing at it, so a retry can't charge twice | Save only after the gateway answers (loses attempts on a crash or timeout) |
| `Idempotency-Key` claimed with `putIfAbsent` before calling the gateway | A repeat returns the same payment; a reused key with a different body → 422; a duplicate still in flight → 409 | Redis `SETNX` or a unique database column |
| Booking types, filters, payment methods, pricing and refund policy are strategies | New ones are added as a class, without editing existing code | `switch` on an enum |
| Money is `long` paise | No rounding or scale bugs | `BigDecimal` with scale 2 |

## Assumptions

- One time zone (Asia/Kolkata).
- Locality is an exact match; no geo search.
- Instant booking starts at the current time; the customer chooses the maid.
- A recurring booking needs an end date and can span at most 90 days.
- Cards are charged by token (`tok_…`); card numbers never reach the service.
- A maid does one job at a time.
- Customers aren't onboarded; `customerId` is a plain identifier. No authentication.
- A booking that's never paid keeps its slot until it's cancelled.

## With more time

- **Async payments** (UPI is asynchronous in reality): a queue with retries and a dead-letter list, in the same shape
  as the `TaskQueue` port in my wallet-ledger service.
- **Hold expiry** so an unpaid booking releases its slot after a few minutes.
- **A real database** with an exclusion constraint on (maid, time range) as the final guard against double-booking.
- **Scheduled charging** of each recurring visit before it happens.
- **Reconciliation** of payments left `INITIATED` by a gateway timeout, by asking the gateway for their status.

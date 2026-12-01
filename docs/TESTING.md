# Tests

```bash
./gradlew test        # everything (about 20 seconds)
./gradlew test --tests '*MaidScheduleTest'
```

Unit tests use the real classes with in-memory storage and a fixed clock, no mocks and no Spring. Mockito isn't used;
the one fake is a gateway that counts calls and can simulate a timeout. API tests start the app with `MockMvc` and pin
the clock to 1 Dec 2026 so example dates stay in the future.

## What each test class proves

| Area | Test class | Proves |
|---|---|---|
| Value objects | `TimeRangeTest`, `LocalTimeRangeTest`, `MoneyTest`, `RecurrenceRuleTest` | Back-to-back visits don't clash; money rounds half-even to the paisa; a recurrence gives the right dates, includes the end date, and is capped |
| Availability | `WeeklyAvailabilityTest` | Window edges, touching windows merged, gaps, visits crossing midnight |
| Double-booking | `MaidScheduleTest` | Overlap found through either neighbour; one clash rejects the whole request; release frees the slot; **50 threads, one slot → exactly one wins** |
| | `AvailabilityServiceTest` | Working hours and schedule combined; a Sunday visit rejects the whole request |
| Search | `MaidFiltersTest`, `MaidSearchServiceTest` | Each filter's boundaries; ranking; a maid busy on one date of a repeating slot is excluded |
| Pricing | `PricingStrategyTest` | Rate × duration; peak surcharge only on peak minutes |
| Visits | `OccurrenceStateTest`, `BookingTest` | Every allowed move and every rejected one; booking status for every mix of visit states |
| Booking | `BookingTypeHandlersTest`, `BookingServiceTest` | Instant starts now; past times rejected; a clash on any date reserves and saves nothing |
| Payments | `PaymentStateTest`, `PaymentServiceTest` | Saved `INITIATED` before the gateway call; gateway timeout → 502 and a retry replays without charging; declined visits stay payable; **20 threads, one key → one charge** |
| | `InMemoryIdempotencyStoreTest`, `PaymentMethodProcessorsTest` | Replay, key reuse, in-flight duplicate; VPA, card token and wallet validation |
| Cancellation | `TieredRefundPolicyTest`, `CancellationServiceTest` | Refund at exactly 24h and 2h; started visits can't be cancelled; series skips past visits; refund timeout leaves the visit cancelled; **pay and cancel racing on one booking always end consistent** |
| API | `MaidControllerTest`, `MaidSearchControllerTest`, `BookingControllerTest`, `PaymentControllerTest` | Status codes, `Location` headers, `ProblemDetail` with `code`, field errors |
| End to end | `MaidBookingFlowIntegrationTest` | The 10-step walkthrough in [API.md](API.md#try-it-end-to-end), over HTTP |

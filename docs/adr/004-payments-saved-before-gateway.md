# ADR-004: Synchronous payments, saved before the gateway call, with idempotency keys

**Status:** accepted

## Context
Payments go to an external gateway (mocked). A call can succeed, be declined, or not answer at all (timeout). Clients
retry, and the same request may arrive twice at once.

## Decision
1. **Synchronous** charge through the `PaymentGateway` port, as the brief asks. Payment methods (card, UPI, wallet) are
   strategies behind `PaymentMethodProcessor`.
2. **Save first:** the payment is saved as `INITIATED` before the gateway is called, then moved to `SUCCEEDED` or
   `FAILED`. If the gateway throws, it stays `INITIATED`: the outcome is unknown, so it is never assumed failed. The
   API returns `502 GATEWAY_ERROR`. Refunds follow the same rule.
3. **Idempotency-Key** (required header): claimed with `putIfAbsent` before charging, with a SHA-256 fingerprint of
   booking + visits + instrument. Same key + same body → the original payment (200); different body → 422; a
   duplicate still running → 409. After a gateway error the key keeps pointing at the `INITIATED` payment, so a retry
   shows it rather than charging again.
4. **Booking lock:** charge and cancel on the same booking run under the same striped lock, so they never interleave.

## Consequences
- No attempt is lost, and no retry can charge twice.
- The booking's lock is held during the gateway call; that only blocks the same booking.
- `INITIATED` payments after a timeout need reconciliation (ask the gateway for their status): listed under "With
  more time".

## Alternatives considered
- **Save only after the gateway answers**: loses the attempt if the process dies mid-call.
- **Async payments over a queue** (the `TaskQueue` port from wallet-ledger): realistic for UPI, but the brief asks for
  "take payment", and async adds a queue, a worker and status polling. Next step if needed.
- **Redis `SET NX` / database unique column** for idempotency once there is more than one instance.

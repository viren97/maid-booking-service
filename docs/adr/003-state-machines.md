# ADR-003: State pattern for visits and payments

**Status:** accepted

## Context
The rubric weights "well-defined state transitions" and "invalid state transitions" highly. A visit can be paid or
cancelled; a payment or refund can succeed or fail.

## Decision
Use the same sealed-class state pattern as wallet-ledger's `TransactionState`:

- `OccurrenceState`: `PENDING_PAYMENT → CONFIRMED`, `PENDING_PAYMENT → CANCELLED`, `CONFIRMED → CANCELLED`.
- `PaymentState` (shared by payments and refunds): `INITIATED → SUCCEEDED | FAILED`.

Each state overrides only the moves it allows; anything else throws `ILLEGAL_STATE_TRANSITION` (409). Entities never
set their own status: the setters are package-private and only the state classes call them. `of(status)` is an
exhaustive `switch`, so a new status doesn't compile until it is mapped.

A booking's status is **derived** from its visits, never stored, so it can't disagree with them.

States were added only where needed: there is no `COMPLETED` (nothing in the brief moves a visit to completed; "has
it started?" is a time check) and no `FAILED` visit (a declined payment leaves the visit payable).

## Alternatives considered
- **Enum with behaviour per constant**: shorter, but mixes data with behaviour and differs from wallet-ledger.
- **Transition table (`Map<Status, Set<Status>>`)**: compact, but transitions can't carry their own side effects
  (recording the payment id, the failure reason).

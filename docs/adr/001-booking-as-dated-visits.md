# ADR-001: A booking is one or more dated visits

**Status:** accepted

## Context
The brief asks for three booking types (instant, scheduled, recurring) behind one abstraction, with pay-per-occurrence
for recurring bookings and cancellation of one occurrence or the whole series.

## Decision
Every `Booking` holds 1..N `Occurrence`s, each a concrete dated visit with its own price and status. Instant and
scheduled bookings have one; a recurring booking's `RecurrenceRule` is expanded into one per date when it is booked.
The type only decides *how the visits are created* (`BookingTypeHandler`, one bean per type).

## Consequences
- Availability, double-booking, payment and cancellation work on visits only, with no special cases per type.
- Paying or cancelling one occurrence vs the whole series is just "one visit" vs "these visits".
- A new booking type is one handler class.
- Recurring bookings need an end date (capped at 90 days) so expansion is bounded.

## Alternatives considered
- **A `Booking` subclass per type**: the types differ only at creation, so subclasses would add classes and casts
  without adding behaviour.
- **Store the rule, expand lazily**: supports open-ended series, but every availability check and payment would have
  to expand it, and "cancel one occurrence" needs exception dates. A rolling window is the next step if open-ended
  series are needed.

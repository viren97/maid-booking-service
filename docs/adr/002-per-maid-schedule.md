# ADR-002: One schedule per maid, a TreeMap and its own lock

**Status:** accepted

## Context
The same maid must never be booked for overlapping visits, including when two customers book at the same moment.
A recurring booking must be all-or-nothing.

## Decision
`MaidSchedule` holds one maid's visits in a `TreeMap` keyed by start time and guards it with its own lock.
`reserveAll` checks every requested visit and inserts them all inside one critical section, or throws
`SlotUnavailableException` listing each clash.

Booked visits never overlap, so a new visit can only clash with the visit starting at or before it (`floorEntry`) or
the first one after it (`higherEntry`): two O(log n) lookups. Visits are half-open (`[start, end)`), so back-to-back
visits are allowed.

## Consequences
- Check and reserve are atomic; a 50-thread test shows exactly one winner for a slot.
- One booking touches one maid, so it takes one lock: no deadlock is possible.
- In-memory only. With a database the same guarantee comes from an exclusion constraint on (maid, time range).

## Alternatives considered
- **List scanned each time**: simplest, O(n) per check.
- **Interval tree**: needed only if a maid could take overlapping jobs.
- **BitSet of 30-minute slots per day**: very fast, but forces a fixed slot size.
- **One global lock**: correct but serialises every booking for every maid.

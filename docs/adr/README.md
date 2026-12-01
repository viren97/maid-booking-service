# Architecture decision records

| # | Decision |
|---|---|
| [001](001-booking-as-dated-visits.md) | A booking is one or more dated visits; booking types differ only in how visits are created |
| [002](002-per-maid-schedule.md) | One schedule per maid: a `TreeMap` by start time with its own lock, all-or-nothing reservation |
| [003](003-state-machines.md) | Sealed-class state pattern for visits and payments; booking status is derived |
| [004](004-payments-saved-before-gateway.md) | Synchronous payments saved as `INITIATED` before the gateway call, with idempotency keys |

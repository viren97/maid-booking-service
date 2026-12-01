# API reference

Base URL: `http://localhost:8080/api/v1` · Interactive docs: `http://localhost:8080/swagger-ui.html` ·
OpenAPI JSON: `http://localhost:8080/v3/api-docs`

- [Conventions](#conventions)
- [Try it end to end](#try-it-end-to-end) (copy-paste walkthrough)
- Endpoints: [Maids](#maids) · [Bookings](#bookings) · [Payments](#payments) · [Cancellations](#cancellations)
- [Errors](#errors)

## Conventions

| Topic | Rule |
|---|---|
| Content type | `application/json` for requests and responses |
| Times | ISO-8601 with offset, e.g. `2026-12-07T09:00:00+05:30`. In a query string, encode `+` as `%2B`. |
| Money | Rupees as a decimal string, e.g. `"600.00"` (stored internally as paise). Currency is INR. |
| IDs | UUID strings |
| Created resources | `201 Created` with a `Location` header |
| Idempotency | `POST …/payments` requires an `Idempotency-Key` header |
| Errors | RFC 7807 `application/problem+json` with an extra `code` field ([list](#errors)) |
| State | In memory; restarting the app clears everything |

## Try it end to end

Needs `curl` and `jq`. Start the app first ([how](RUNNING.md)). Every step builds on the previous one. The dates
are in December 2026; bookings must be in the future, so if you run this later, move the dates forward.
`MaidBookingFlowIntegrationTest` runs these same steps on every build.

```bash
BASE=http://localhost:8080/api/v1
```

**1. Onboard a maid** (works Monday to Saturday, 08:00–14:00)

```bash
MAID=$(curl -s -X POST $BASE/maids -H 'Content-Type: application/json' -d '{
  "name": "Asha", "gender": "FEMALE", "locality": "Koramangala", "rating": 4.6,
  "skills": ["deep-cleaning"],
  "services": [
    {"serviceType": "CLEANING", "hourlyRate": "300.00"},
    {"serviceType": "COOKING",  "hourlyRate": "400.00"}
  ],
  "availability": [
    {"day": "MONDAY", "from": "08:00", "to": "14:00"}, {"day": "TUESDAY",  "from": "08:00", "to": "14:00"},
    {"day": "WEDNESDAY", "from": "08:00", "to": "14:00"}, {"day": "THURSDAY", "from": "08:00", "to": "14:00"},
    {"day": "FRIDAY", "from": "08:00", "to": "14:00"}, {"day": "SATURDAY", "from": "08:00", "to": "14:00"}
  ]
}' | jq -r .id); echo $MAID
```

**2. Search for maids free on 9 Dec, 10:00–11:00**

```bash
curl -s "$BASE/maids?locality=Koramangala&serviceType=CLEANING&startAt=2026-12-09T10:00:00%2B05:30&durationMinutes=60&minRating=4" | jq
```

**3. Book that slot** (a scheduled booking for another customer)

```bash
SCHEDULED=$(curl -s -X POST $BASE/bookings -H 'Content-Type: application/json' -d "{
  \"type\": \"SCHEDULED\", \"customerId\": \"cust-7\", \"maidId\": \"$MAID\", \"serviceType\": \"CLEANING\",
  \"startAt\": \"2026-12-09T10:00:00+05:30\", \"durationMinutes\": 60
}" | jq -r .id); echo $SCHEDULED
```

**4. Try a recurring booking that clashes.** Mondays and Wednesdays 09:00–11:00 includes 9 Dec, so nothing is
booked and you get `409` listing the clashing date.

```bash
curl -s -X POST $BASE/bookings -H 'Content-Type: application/json' -d "{
  \"type\": \"RECURRING\", \"customerId\": \"cust-42\", \"maidId\": \"$MAID\", \"serviceType\": \"CLEANING\",
  \"recurrence\": {\"daysOfWeek\": [\"MONDAY\", \"WEDNESDAY\"], \"startTime\": \"09:00\", \"durationMinutes\": 120,
                   \"fromDate\": \"2026-12-07\", \"untilDate\": \"2026-12-30\"}
}" | jq
```

**5. Book Mondays only** → 4 visits (7, 14, 21, 28 Dec) at ₹600 each

```bash
RECURRING=$(curl -s -X POST $BASE/bookings -H 'Content-Type: application/json' -d "{
  \"type\": \"RECURRING\", \"customerId\": \"cust-42\", \"maidId\": \"$MAID\", \"serviceType\": \"CLEANING\",
  \"recurrence\": {\"daysOfWeek\": [\"MONDAY\"], \"startTime\": \"09:00\", \"durationMinutes\": 120,
                   \"fromDate\": \"2026-12-07\", \"untilDate\": \"2026-12-30\"}
}" | jq -r .id); echo $RECURRING
curl -s $BASE/bookings/$RECURRING | jq
```

**6. Pay for every unpaid visit by UPI**

```bash
curl -s -X POST $BASE/bookings/$RECURRING/payments -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: pay-recurring-1' \
  -d '{"instrument": {"method": "UPI", "vpa": "cust42@okicici"}}' | jq
```

**7. Send the same request again** → `200` with the same payment; nothing is charged twice

```bash
curl -s -i -X POST $BASE/bookings/$RECURRING/payments -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: pay-recurring-1' \
  -d '{"instrument": {"method": "UPI", "vpa": "cust42@okicici"}}'
```

**8. A declined payment.** The mock gateway declines the VPA `fail@upi`; the visit stays `PENDING_PAYMENT` so it
can be paid again.

```bash
curl -s -X POST $BASE/bookings/$SCHEDULED/payments -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: pay-scheduled-1' \
  -d '{"instrument": {"method": "UPI", "vpa": "fail@upi"}}' | jq
```

**9. Cancel one visit** (14 Dec) → refunded in full because it's more than 24h away

```bash
VISIT=$(curl -s $BASE/bookings/$RECURRING | jq -r '.occurrences[1].id')
curl -s -X POST $BASE/bookings/$RECURRING/occurrences/$VISIT/cancellations | jq
```

**10. Cancel the rest of the series**

```bash
curl -s -X POST $BASE/bookings/$RECURRING/cancellations | jq
```

## Maids

### `POST /maids`: onboard a maid

Request: see step 1. `services` lists what the maid offers and the hourly rate for each; `availability` is the
weekly working hours (a day can have several windows).

`201 Created`, `Location: /api/v1/maids/{id}`

```json
{
  "id": "6f1c2a4e-…", "name": "Asha", "gender": "FEMALE", "locality": "koramangala", "rating": 4.6,
  "skills": ["deep-cleaning"],
  "services": [{"serviceType": "CLEANING", "hourlyRate": "300.00"}, {"serviceType": "COOKING", "hourlyRate": "400.00"}],
  "availability": [{"day": "MONDAY", "from": "08:00", "to": "14:00"}]
}
```

Errors: `400` for a missing field, a rating outside 0–5, a non-positive rate, or a window whose `from` isn't before `to`.

### `GET /maids/{id}`

`200` with the body above · `404` if unknown.

### `GET /maids`: search

Returns only maids who offer the service in that locality **and are free for every requested slot**.

| Parameter | Required | Notes |
|---|---|---|
| `locality` | yes | Exact match, case-insensitive |
| `serviceType` | yes | `CLEANING`, `COOKING`, `DISHWASHING` |
| `startAt` + `durationMinutes` | one slot | A single visit (instant or scheduled) |
| `daysOfWeek` + `startTime` + `durationMinutes` + `fromDate` + `untilDate` | repeating slot | e.g. `daysOfWeek=MONDAY,WEDNESDAY&startTime=09:00` |
| `minRating` | no | 0–5 |
| `minPrice`, `maxPrice` | no | Hourly rate for `serviceType` |
| `skills` | no | Comma-separated; the maid must have all of them |
| `gender` | no | `FEMALE`, `MALE`, `OTHER` |

`200`

```json
[{"id": "6f1c2a4e-…", "name": "Asha", "locality": "koramangala", "rating": 4.6, "gender": "FEMALE",
  "skills": ["deep-cleaning"], "hourlyRate": "300.00"}]
```

Errors: `400` if neither a single slot nor a repeating slot is given, or both are.

## Bookings

### `POST /bookings`

`type` picks the shape of the request. Every visit is checked against the maid's weekly hours and existing visits;
if any one is unavailable, nothing is booked.

| `type` | Extra fields | Visits created |
|---|---|---|
| `INSTANT` | `durationMinutes` | One, starting now. Only works inside the maid's working hours. |
| `SCHEDULED` | `startAt`, `durationMinutes` | One, at `startAt` (must be in the future) |
| `RECURRING` | `recurrence`: `daysOfWeek`, `startTime`, `durationMinutes`, `fromDate`, `untilDate` | One per matching date |

All types also need `customerId`, `maidId`, `serviceType`. Examples: steps 3–5.

`201 Created`, `Location: /api/v1/bookings/{id}`

```json
{
  "id": "b7d0…", "type": "RECURRING", "status": "PENDING_PAYMENT",
  "customerId": "cust-42", "maidId": "6f1c2a4e-…", "serviceType": "CLEANING", "totalAmount": "2400.00",
  "occurrences": [
    {"id": "o-1…", "startAt": "2026-12-07T09:00:00+05:30", "endAt": "2026-12-07T11:00:00+05:30",
     "price": "600.00", "status": "PENDING_PAYMENT", "paymentId": null}
  ]
}
```

`status` is worked out from the visits: all `CANCELLED` → `CANCELLED`; every visit that isn't cancelled is
`CONFIRMED` → `CONFIRMED`; otherwise `PENDING_PAYMENT`.

Errors: `400` invalid request · `404` unknown maid · `409 SLOT_UNAVAILABLE` (with `conflicts`, see [Errors](#errors)).

### `GET /bookings/{id}`

`200` with the body above · `404` if unknown.

## Payments

### `POST /bookings/{id}/payments`

Header `Idempotency-Key` (required, any unique string per payment attempt).

```json
{
  "occurrenceIds": ["o-1…", "o-2…"],
  "instrument": {"method": "UPI", "vpa": "cust42@okicici"}
}
```

- `occurrenceIds` is optional. Leave it out to pay for every visit still `PENDING_PAYMENT`. For a recurring booking,
  pass the ids to pay visit by visit.
- `instrument` by method: `{"method": "CARD", "cardToken": "tok_visa"}` · `{"method": "UPI", "vpa": "name@bank"}` ·
  `{"method": "WALLET", "walletId": "w-123"}`.
- The mock gateway approves everything except the VPA `fail@upi`, card token `tok_declined`, and wallet id
  `w-declined`.

`201 Created`, `Location: /api/v1/payments/{id}`. The payment is saved as `INITIATED` before the gateway is called,
then becomes `SUCCEEDED` or `FAILED`. A declined payment is still recorded, with `status: "FAILED"`.

```json
{
  "id": "p-9…", "bookingId": "b7d0…", "occurrenceIds": ["o-1…", "o-2…"], "amount": "1200.00",
  "method": "UPI", "status": "SUCCEEDED", "gatewayReference": "MOCK-5f2e…", "failureReason": null,
  "createdAt": "2026-12-01T12:40:00+05:30"
}
```

| Case | Response |
|---|---|
| Same key, same body | `200` with the original payment |
| Same key, different body | `422 IDEMPOTENCY_KEY_REUSED` |
| Same key while the first request is still running | `409 REQUEST_IN_PROGRESS` |
| A visit is already paid or cancelled | `409 ILLEGAL_STATE_TRANSITION` |
| A visit isn't part of this booking | `404` |
| No unpaid visits left | `409 ILLEGAL_STATE_TRANSITION` |
| Gateway didn't answer | `502 GATEWAY_ERROR`; the payment stays `INITIATED` (outcome unknown). Retrying with the same key returns it (`200`) without charging again. |

### `GET /payments/{id}`

`200` with the body above · `404` if unknown.

## Cancellations

### `POST /bookings/{id}/occurrences/{occurrenceId}/cancellations`: one visit
### `POST /bookings/{id}/cancellations`: the whole series

No request body. Cancelling the series cancels every visit that hasn't started and isn't already cancelled; visits
in the past are left as they are. The slot is freed straight away.

Refunds apply only to paid visits. Like a payment, a refund is saved as `INITIATED` before the gateway is called; if
the gateway doesn't answer, the visit is still cancelled and the refund stays `INITIATED`.

| Time before the visit starts | Refund |
|---|---|
| 24 hours or more | 100% |
| 2 to 24 hours | 50% |
| Under 2 hours | 0% |

`201 Created`

```json
{
  "bookingId": "b7d0…", "bookingStatus": "PENDING_PAYMENT",
  "cancelledOccurrenceIds": ["o-2…"],
  "refunds": [{"id": "r-3…", "occurrenceId": "o-2…", "paymentId": "p-9…", "amount": "600.00", "status": "SUCCEEDED"}]
}
```

Errors: `404` unknown booking or visit · `409 ILLEGAL_STATE_TRANSITION` visit already cancelled, or no upcoming
visits left in the series · `409 CANCELLATION_NOT_ALLOWED` visit already started.

## Errors

```json
{
  "type": "about:blank", "title": "Slot unavailable", "status": 409,
  "detail": "Maid 6f1c2a4e-… is not available for 1 of the requested visits",
  "instance": "/api/v1/bookings", "code": "SLOT_UNAVAILABLE",
  "conflicts": [{"startAt": "2026-12-09T09:00:00+05:30", "endAt": "2026-12-09T11:00:00+05:30"}]
}
```

| Status | `code` | When |
|---|---|---|
| 400 | `VALIDATION_FAILED` | Missing or invalid field; `errors` lists each field |
| 404 | `NOT_FOUND` | Unknown maid, booking, visit or payment |
| 409 | `SLOT_UNAVAILABLE` | Maid is busy or outside working hours for a requested visit |
| 409 | `ILLEGAL_STATE_TRANSITION` | e.g. paying for a cancelled visit, cancelling twice |
| 409 | `CANCELLATION_NOT_ALLOWED` | Visit has already started |
| 409 | `REQUEST_IN_PROGRESS` | Duplicate payment request while the first is still running |
| 422 | `IDEMPOTENCY_KEY_REUSED` | Same `Idempotency-Key` with a different body |
| 502 | `GATEWAY_ERROR` | The payment gateway didn't answer; the payment stays `INITIATED` |

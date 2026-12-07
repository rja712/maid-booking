# Maid Booking

Backend for a maid booking app. You can add maids, search them, book them, pay and cancel.

Java 17, Spring Boot 3.5, Maven, H2 database, Flyway, springdoc (Swagger).

## How to run

You need Java 17 or above and Maven.

```bash
mvn spring-boot:run
```

App starts on `http://localhost:8080`.

API docs (Swagger):

- `http://localhost:8080/swagger-ui.html` - see every API and try it from the browser.
- `http://localhost:8080/v3/api-docs` - the same thing as an OpenAPI JSON file. Postman can import it.

To run the tests:

```bash
mvn test
```

Important: the database is wiped and rebuilt on every start. Flyway runs clean and migrate each time. Sample maids are loaded from `V8__insert_sample_maids.sql`. So do not expect your data to stay after a restart.

## How to use

The Postman collection "Maid Booking" has every API with tests. Run the folders in this order: Maid Onboarding, Discovery, Booking, Payment, Cancellation. Cancellation needs a paid plan, so it must run after Payment.

All errors come back as `{"message": "..."}` with 400, 404 or 409.

### 1. Add a maid

`POST /api/maids`

```json
{
  "name": "Farah",
  "governmentId": "123456789012",
  "gender": "FEMALE",
  "locality": "Whitefield",
  "serviceTypes": ["CLEANING"],
  "pricePerHour": 300,
  "workingHours": [
    {"dayOfWeek": "MONDAY", "startTime": "09:00", "endTime": "17:00"}
  ]
}
```

- governmentId is a 12 digit Aadhaar number. Same governmentId twice gives 409.
- Working hours on the same day must not overlap.

### 2. Search maids

`GET /api/maids/search?date=2026-12-14&localities=Whitefield,Koramangala&serviceTypes=CLEANING,COOKING`

- `date` is required. Only maids who work on this day.

Optional filters:

- `localities` - maids in any of these. Not given means all localities.
- `serviceTypes` - maids who offer any of these. Not given means all services.
- `startTime` and `endTime` (like `10:00`, `12:00`) - only maids who work and are free in this time on that date.
- `minRating`, `maxPricePerHour`, `gender`

To add a new filter, add a new `MaidFilter` class. The search picks it up on its own.

### 3. Book a maid

`POST /api/bookings`

Three booking types:

- `INSTANT` - starts now. Do not send startTime.
- `SCHEDULED` - one visit at startTime.
- `RECURRING` - many visits from a cron, for example every weekday at 10am, till endDate.

```json
{
  "customerId": "customer-1",
  "maidId": 6,
  "serviceType": "CLEANING",
  "bookingType": "RECURRING",
  "startTime": "2026-12-21T10:00",
  "durationInMinutes": 60,
  "cronExpression": "0 0 10 * * MON-FRI",
  "endDate": "2026-12-25"
}
```

- The response has the plan id, the visit ids, the total amount and `holdExpiresAt`.
- The plan starts as `RESERVED`. You have 15 minutes to pay. After that the slot is free again and the plan can not be paid.
- SCHEDULED and RECURRING must start at least 15 minutes from now. For sooner, use INSTANT.
- If even one visit of a recurring plan clashes, the whole booking is rejected.
- A recurring plan can have at most 100 visits.

### 4. Pay

`POST /api/payments` with header `Idempotency-Key: <any unique string>`

```json
{
  "bookingPlanId": 4,
  "method": "UPI"
}
```

- Methods: `CARD`, `UPI`, `WALLET`.
- One payment covers the whole plan, all visits upfront. Each visit still keeps its own amount, so a single visit can be refunded later.
- Same key again gives back the same payment. No second charge.
- Payment gateway is a mock. It answers at random: 80% success (201), 10% failed (402), 10% pending (202). A pending payment is settled by a background job.

### 5. Cancel

`POST /api/cancellations`

```json
{"scope": "SINGLE_VISIT", "id": 13}
```

```json
{"scope": "WHOLE_PLAN", "id": 8}
```

- For SINGLE_VISIT, id is the visit id. For WHOLE_PLAN, id is the plan id.
- Only paid plans can be cancelled.
- Only visits that have not started are cancelled. Past visits stay as they are.
- WHOLE_PLAN: every future visit is cancelled and the plan becomes `TERMINATED`.
- SINGLE_VISIT on a RECURRING plan: only that visit is cancelled. The plan stays `CONFIRMED` and its other visits stay booked.
- SINGLE_VISIT on an INSTANT or SCHEDULED plan: the plan has one visit, so it becomes `TERMINATED`.
- Only `CONFIRMED` plans can be cancelled. A `TERMINATED` plan gives 409.
- The cancelled slot is free again right away. Anyone can book it.
- Cancelling the same visit again is fine while the plan is `CONFIRMED`. It just cancels nothing.
- Refund is not paid in the same call. One PENDING refund is saved per cancel, for the whole plan. It lists the cancelled visit ids (table `refund_visit`) and holds the total amount. A visit id is unique there, so one visit can never be refunded twice. The cancel touches only the database. A relay job then queues it, and a subscriber pays it. See "Refund outbox" below.

Refund policy: full refund if you cancel 24 hours or more before the visit, 50% after that.

## How it works

### Statuses

```
Plan:    RESERVED -> PAYMENT_IN_PROGRESS -> CONFIRMED -> TERMINATED (whole plan cancelled, or the one visit of an INSTANT or SCHEDULED plan)
         PAYMENT_IN_PROGRESS -> TERMINATED (payment failed)
Visit:   BOOKED -> CANCELLED
Payment: PENDING -> SUCCESS or FAILED
Refund:  PENDING -> PAYMENT_IN_PROGRESS -> REFUNDED
```

There is no EXPIRED status. A RESERVED plan whose `holdExpiresAt` is past is expired. Booking, search and payment all check that time.

A failed payment ends the plan: it becomes TERMINATED and the slot is free. Book again to retry. A failed refund puts the refund back to PENDING, so the relay queues it again after `requeue-after`.

### When is a maid busy

A visit blocks the maid if the visit is BOOKED and its plan is:

- CONFIRMED or PAYMENT_IN_PROGRESS
- RESERVED, and the hold time is not over yet

Booking and search both use this same rule.

### No double booking

- Booking, paying and cancelling all take a lock on the maid (`maid:{id}`). So two people cannot change the same maid's calendar at the same time.
- The lock is held only for a few milliseconds. The payment gateway call happens after the lock is released.
- While money is moving, the plan is PAYMENT_IN_PROGRESS. That status keeps the slot blocked, even if the hold time runs out.

### Payment safety

- We save the payment as PENDING first, then call the gateway, then update it. So we never charge without a record.
- The payment id is sent to the gateway as its idempotency key. Asking again never charges twice.
- If the gateway does not answer, the payment stays PENDING. A job calls the gateway's status check every minute until it gets a clear answer. It never sends the payment again.
- The gateway has two calls: `initiatePayment` (charge) and `checkStatus` (read only). A payment the gateway never saw comes back FAILED, so no money moved.

### Refund outbox

The Refund table is the outbox. There is no separate outbox table.

```
cancel tx:   save Refund (PENDING, queued_at = null)
relay job:   find PENDING with queued_at null or old -> publish RefundRequestedEvent(refundId) -> set queued_at
subscriber:  SpringEventSubscriber (@Async @EventListener) or RabbitEventSubscriber (@RabbitListener)
handler:     EventHandlerFactory picks by event type name -> RefundRequestedHandler -> processRefund
process:     claim PENDING -> PAYMENT_IN_PROGRESS -> gateway -> REFUNDED, or back to PENDING
```

- Package rule: `event` moves messages and never imports a feature. Each feature owns its event record (`model/event`), its producer and its `EventHandler`.
- Cancel never calls the broker, so a broker outage never fails a cancel.
- Publish first, then mark. A crash in between only means a duplicate message.
- A lost message is sent again after `requeue-after`.
- Every subscriber must be idempotent. The conditional claim makes duplicates harmless.
- Spring transport: in memory, lost on crash, no JSON. Rabbit transport: durable, shared by all instances, JSON body, retry 3 times, then dropped. The relay covers both.

### Background jobs

| Job | Every | What it does |
|---|---|---|
| PaymentReconciliationJob | 1 min | Checks the gateway status of PENDING payments older than 5 minutes. A payment still PENDING after 30 minutes is logged as an error for a person to check. It stays PENDING. |
| RefundRelayJob | 10 s | Outbox relay. Publishes one `RefundRequestedEvent` per PENDING refund not queued yet (or queued longer than 5 min ago), then sets `queued_at`. One instance at a time, through the lock provider. |

### Where to plug in new things

Each of these is an interface or base class with a factory. Add a new class, nothing else changes.

| What | Base | Picked by |
|---|---|---|
| Booking type | `BookingStrategy` | bookingType in request |
| Pricing | `PricingStrategy` | `booking.pricing.type` |
| Refund policy | `RefundPolicy` | `booking.refund.policy` |
| Payment method | `PaymentProcessor` | method in request |
| Lock | `LockProvider` | `booking.lock.type` |
| Event pub/sub | `EventPublisher` + subscriber | `booking.event.type` |
| Event handler | `EventHandler<T>` | event type name |
| Search filter | `MaidFilter` | always on |

## Config

All in `application.yml`.

| Key | Default | Meaning |
|---|---|---|
| booking.hold.ttl | 15m | Time to pay after booking. Also the minimum lead time. |
| booking.recurring.max-visits | 100 | Max visits in one recurring plan |
| booking.lock.type | local | local only for now |
| booking.lock.wait-timeout | 2s | How long to wait for the maid lock before 409 |
| booking.pricing.type | standard | standard or weekend |
| booking.pricing.weekend-surcharge-percent | 20 | Extra on Saturday and Sunday |
| booking.refund.policy | time-based | time-based or full |
| booking.refund.full-refund-before | 24h | Cancel before this for a full refund |
| booking.event.type | spring | spring (in-process) or rabbit |
| booking.event.relay-interval | 10s | How often the refund relay runs |
| booking.event.requeue-after | 5m | A PENDING refund queued longer ago than this is queued again |
| booking.event.rabbit.queue | maid-booking.events | One queue for all events; the message type header names the event |
| spring.rabbitmq.* | localhost:5672 | Connection, prefetch, retry. Only used when type is rabbit |
| booking.payment.max-pending-age | 30m | A payment still PENDING after this is logged as an error. Nothing is changed; a person must check it |
| booking.payment.reconcile-only-older-than | 5m | Job leaves younger PENDING payments alone, so it does not race the live payment call |

## Do

- Send a new Idempotency-Key for every new payment. Reuse it only to retry the same payment.
- Pay within 15 minutes of booking.
- Use INSTANT for a visit that starts in less than 15 minutes.
- Run only one instance of the app. See below.

## Do not

- Do not run two instances. The lock lives in memory, so two instances can double book.
- Do not keep data you care about in this database. It is wiped on every start.
- Do not reuse an Idempotency-Key for a different plan. You will just get the old payment back, not a new one.
- Do not cancel an unpaid plan. Let the hold expire.

## Assumptions

- A customer is just a customerId string. No login.
- A visit cannot cross midnight.
- Search with a time range checks one day only, the given date.
- One payment per plan, paid upfront for all visits.
- A refund goes back through the same method that was used to pay.
- The payment gateway is a mock with random answers. (80% mock success)

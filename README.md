# TravelBook

Books a flight, a hotel and a car as one trip: **all of them or none**, although suppliers are slow or down.
Microservices with Spring Boot 3.5 (Java 17), RabbitMQ, one MySQL database per service and an API Gateway.

## Start

Everything in Docker (first build downloads images and libraries):

```powershell
docker compose up --build
```

Allow about 2 GB of free memory. If Docker stops answering, close other programs and build one service at a time
(`docker compose build booking-service`, and so on).

Erase the data with `docker compose down -v`. The SQL scripts in `sql/` only run on an empty database.

Without building images (needs a JDK 17 or newer): `demo\start.ps1`, then `demo\load-data.ps1`, and `demo\stop.ps1`.
Do not run both ways at the same time: they use the same ports.

## Ports

| Part | Port |
|---|---|
| API Gateway (use this one) | 8080 |
| flight / hotel / car / payment | 8083 / 8084 / 8085 / 8086 |
| booking | 8088 |
| MySQL | 3307 |
| RabbitMQ / management (`travelbook` / `travelbook123`) | 5672 / 15672 |

Swagger: http://localhost:8080/swagger-ui.html (pick "Booking Service").

## Routes

| Request | Effect |
|---|---|
| `POST /api/bookings` | Book a trip (answers `PENDING`) |
| `GET /api/bookings/{id}` | State, total, reason of failure |
| `GET /api/bookings/{id}/events` | History of the trip |
| `PUT /api/bookings/{id}/cancel` | Cancel, release and refund |
| `/api/flights`, `/api/hotels`, `/api/cars`, `/api/payments` | Supplier and payment data |

Examples are in `requests.http`.

## Events

Topic exchange `travelbook.events`. Every message has `eventId`, `bookingId`, `type`, `version`, `occurredAt`, `payload`.

| Routing key | From -> to |
|---|---|
| `{flight,hotel,car}.reservation.requested` | booking -> supplier |
| `{flight,hotel,car}.reserved`, `.reservation.failed` | supplier -> booking |
| `{flight,hotel,car}.cancellation.requested` | booking -> supplier |
| `payment.requested`, `payment.refund.requested` | booking -> payment |
| `payment.completed`, `payment.failed` | payment -> booking |
| `trip.requested`, `.confirmed`, `.failed`, `.cancelled` | booking -> history |

Each service has its own durable queues. A message that still fails after 3 attempts goes to `<queue>.dlq`.

## Resilience

- A stopped service finds its messages waiting when it restarts.
- A failed trip releases every reservation; a late reply or payment is released or refunded.
- A trip whose suppliers do not answer within `travelbook.booking.max-wait` (5 minutes) fails.
- Duplicates are harmless: one reservation per trip, one payment per trip, events stored once.
- Availability is checked with a row lock, so the last seat cannot be sold twice.
- Slow supplier: `$env:SUPPLIER_DELAY_MS=10000; docker compose up -d`.

## Demo scenarios

```powershell
powershell -ExecutionPolicy Bypass -File scripts\scenarios.ps1 nominal
```

Replace `nominal` with `stopped`, `broken` or `duplicate`.

## Known limits

- `auth-service` is not part of this setup and the routes are not protected.
- No currency conversion: a trip in another currency than the suppliers' fails.
- Suppliers and payment are simulated.
- No outbox: a message lost between the database commit and RabbitMQ is only covered by the time limit.

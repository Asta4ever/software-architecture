# Runtime Validation Report

**Generated**: 2026-12-19T10:36:00+01:00  
**Target**: `D:\iit\2 anne\architecture logicielle\TravelBookProjet`

## Summary

| Step | Status | Exit Code | Details |
|---|---|---:|---|
| Docker/Compose | PASS | 0 | Docker daemon available; `docker compose config` valid; MySQL/RabbitMQ already running |
| Startup — API Gateway | PASS | 0 | `mvnw.cmd spring-boot:run`; Netty started on 8080; `/actuator/health` returned 200 |
| Startup — Auth Service | FAIL | 1 | JPA schema validation rejected UUID column type before HTTP startup |
| Clean Maven tests | FAIL | 1 (6 modules) | Gateway PASS; Auth/Hotel JPA errors; Booking/Flight/Car/Payment compile errors |
| Auth unit tests | PASS | 0 | 3 new test files; 5 passed, 0 failed |
| REST/API routes | FAIL | n/a | Gateway health 200; auth route 404; flight route 500 |
| RabbitMQ application messaging | FAIL | n/a | Broker API responds; no app queues and `travelbook.events` not declared |
| E2E | UNVERIFIED | n/a | Full Saga cannot run because business services do not build/start |

**Overall**: FAIL — the project is not runnable end-to-end.

## Environment

```text
docker: AVAILABLE — Docker 29.8.2; daemon answered docker info
node: AVAILABLE — v24.18.0
playwright: NOT REQUIRED — API-only project; no browser-rendered UI
infra-tier: PRIMARY(Docker-based) — MySQL and RabbitMQ containers reachable
browser-tier: SKIPPED — no browser UI; REST/API checks are applicable
```

## Test evidence

- `docker compose config`: rc 0.
- `docker compose up -d mysql rabbitmq`: rc 0; containers reported Running. No volumes were deleted.
- MySQL schema inspection: all six service databases and expected existing tables found.
- RabbitMQ Management API: overview endpoint succeeded; application queue list empty; `travelbook.events` lookup returned 404.
- Gateway startup log: `Started ApiGatewayApplication`; health endpoint returned HTTP 200.
- Auth startup log: Hibernate reports `users.id` found as `CHAR`, expected `BINARY(16)`; process exited rc 1.
- Gateway `mvnw.cmd clean test`: rc 0; 1 test, 0 failures/errors.
- Auth `mvnw.cmd clean test`: rc 1; context test errored on schema validation.
- Hotel `mvnw.cmd clean test`: rc 1; context test errored on schema validation.
- Booking, Flight, Car, Payment `mvnw.cmd clean test`: rc 1; clean compilation cannot resolve `JacksonJsonMessageConverter`.
- Auth isolated test command: rc 0; 5 tests passed across the new `JwtServiceTest`, `AuthRequestValidationTest`, and `PasswordEncodingTest`.
- HTTP probes through Gateway: `/actuator/health` → 200; `/api/auth/me` → 404; `/api/flights` → 500.

## Issues found

| # | Severity | Description | Status |
|---:|---|---|---|
| 1 | Critical | Booking/Flight/Car/Payment source references AMQP converter class absent from the POM-managed AMQP version | Open |
| 2 | Critical | UUID JPA mappings expect BINARY(16), existing MySQL UUID columns are CHAR(36) | Open |
| 3 | Critical | Entity columns differ from existing SQL in all six business databases | Open |
| 4 | High | phpMyAdmin and Auth Service both claim host port 8081 | Open |
| 5 | High | RabbitMQ app credentials differ from Compose credentials; application queues/exchange absent | Open |
| 6 | High | Reservation request consumers missing in Flight/Hotel/Car; Payment has no payment-event consumer | Open |
| 7 | High | JWT authorization is not enforced by Gateway/business services; role protection not demonstrated | Open |
| 8 | Medium | Gateway uses deprecated Spring Cloud route property prefix | Open |
| 9 | Medium | Gateway has no `/api/exchange-rates` route | Open |
| 10 | Medium | Auth configured expiration property does not match the property read by `JwtService` | Open |

## Verdict

```yaml
environment:
  docker: AVAILABLE — Docker 29.8.2; daemon responded
  node: AVAILABLE — v24.18.0
  playwright: NOT_REQUIRED — API-only project
  infra-tier: PRIMARY(Docker-based) — MySQL and RabbitMQ available
  browser-tier: SKIPPED — no browser UI
startup: FAIL — Gateway started in about 8 seconds, but Auth exited rc 1 during Hibernate schema validation
integration: FAIL — exit_code: 1 for six of seven clean Maven test commands; gateway alone passed
e2e: UNVERIFIED — exit_code: n/a; no complete service flow could start
overall: FAIL — unresolved compile and schema errors prevent runtime validation of business endpoints
```

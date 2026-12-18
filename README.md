# tdb-vazhipadu-backend

Vazhipadu (temple offering) booking service for a temple board.

## Stack
- Java 21, Spring Boot 3.5
- H2 (in-memory) with Flyway migrations
- JUnit 5 and Spring Boot Test

## Run the app
```bash
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
```
The app runs on http://localhost:8080.

## Run the tests
```bash
./mvnw test
```

## API
All errors are `application/problem+json` (RFC 7807): `400` invalid input (with `errors[]` per field), `404` unknown id, `409` business rule (with `code`, e.g. `OFFERING_INACTIVE`, `DAILY_LIMIT_EXCEEDED`, `ORDER_ALREADY_CANCELLED`, `ORDER_ALREADY_PERFORMED`).

An offering's optional `dailyLimit` caps the total quantity bookable per booking date (null = unlimited). It holds under simultaneous requests.

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/temples` | Create a temple `{"name"}` |
| GET | `/api/temples/{id}` | Get a temple |
| POST | `/api/temples/{templeId}/offerings` | Add an offering `{"name","price","active"?,"dailyLimit"?}` |
| GET | `/api/temples/{templeId}/offerings` | List a temple's offerings |
| PUT | `/api/temples/{templeId}/offerings/{id}` | Update name, price, active flag, daily limit |
| POST | `/api/temples/{templeId}/orders` | Place an order; the server computes the total |
| GET | `/api/temples/{templeId}/orders?date=&status=&phone=&size=&cursor=` | Search orders, newest first, keyset-paged |
| GET | `/api/orders/{id}` | Get an order with its lines |
| POST | `/api/orders/{id}/cancel` | Cancel a confirmed order (frees its daily limit) |
| GET | `/api/temples/{templeId}/reports/daily-collection?date=YYYY-MM-DD` | Total and per-offering quantity/amount for orders placed that IST day (cancelled excluded) |

Example:
```bash
curl -s -X POST localhost:8080/api/temples -H 'Content-Type: application/json' -d '{"name":"Sree Padmanabha"}'
curl -s -X POST localhost:8080/api/temples/1/offerings -H 'Content-Type: application/json' -d '{"name":"Pushpanjali","price":30}'
curl -s -X POST localhost:8080/api/temples/1/offerings -H 'Content-Type: application/json' -d '{"name":"Archana","price":50}'
curl -s -X POST localhost:8080/api/temples/1/orders -H 'Content-Type: application/json' -d '{
  "devoteeName":"Anand","devoteePhone":"9876543210","nakshatra":"ROHINI","bookingDate":"2099-01-15",
  "items":[{"offeringId":1,"quantity":2},{"offeringId":2,"quantity":1}]}'   # totalAmount: 110.00

curl -s 'localhost:8080/api/temples/1/orders?phone=9876543210&size=20'
# -> {"items":[...], "nextCursor": 123}; next page: add &cursor=123 (null nextCursor = last page)

curl -s -X POST localhost:8080/api/orders/1/cancel
curl -s 'localhost:8080/api/temples/1/reports/daily-collection?date=2026-12-18'
```

Days are Indian Standard Time (`Asia/Kolkata`). Timestamps are stored in UTC; the report converts an IST date to the UTC range `[date 00:00 IST, next day 00:00 IST)`.

## Pull requests
| Problem | PR |
|---|---|
| P1 – Offerings and Orders API | [#1](https://github.com/eaiswarya/tdb-vazhipadu-backend/pull/1) |
| P2 – Order Search | [#2](https://github.com/eaiswarya/tdb-vazhipadu-backend/pull/2) |
| P3 – Daily Limits | [#3](https://github.com/eaiswarya/tdb-vazhipadu-backend/pull/3) |
| P4 – Cancellation and Daily Collection | [#4](https://github.com/eaiswarya/tdb-vazhipadu-backend/pull/4) |

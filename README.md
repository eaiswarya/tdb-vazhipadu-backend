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
./mvnw test      # all tests
./mvnw verify    # tests + JaCoCo gate (line and branch coverage >= 90%); report in target/site/jacoco/index.html
```

## API
All errors are `application/problem+json` (RFC 7807): `400` validation (with `errors: [{field, message}]`), `404` unknown id, `409` business rule (with a `code`, e.g. `OFFERING_INACTIVE`).

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/temples` | Create a temple `{name}` |
| GET | `/api/temples/{id}` | Get a temple |
| POST | `/api/temples/{templeId}/offerings` | Add an offering `{name, price, active, dailyLimit?}` |
| GET | `/api/temples/{templeId}/offerings` | List a temple's offerings |
| PUT | `/api/offerings/{id}` | Update an offering `{name, price, active, dailyLimit?}` |
| POST | `/api/orders` | Place an order; the server computes the total |
| GET | `/api/orders/{id}` | Get an order with its lines |
| GET | `/api/temples/{templeId}/orders?date=&status=&phone=&cursor=&size=` | Search a temple's orders (all filters optional) |
| POST | `/api/orders/{id}/cancel` | Cancel an order (frees its daily limit; `409` if already cancelled) |
| GET | `/api/temples/{templeId}/collections?date=YYYY-MM-DD` | Daily collection: amount and quantity per offering, and the total |

**Daily limits.** `dailyLimit` is optional (omit or `null` = unlimited). It caps the total quantity booked per booking date; an order that would exceed it is rejected with `409` and `code: DAILY_LIMIT_EXCEEDED`. The check holds under simultaneous orders (offering rows are locked while the limit is checked).

**Daily collection.** Days are Indian Standard Time. An order counts on the IST date it was *placed* (an order placed at 00:15 IST on 16 Jan is in the 16 Jan report). Cancelled orders are excluded. Amounts use the price at the time of ordering, and `totalAmount` is the exact sum of the per-offering amounts.

**Search paging.** Results are newest first. `size` is 1–100 (default 20). Each response is `{items, nextCursor}`; pass `nextCursor` as `cursor` for the next page (`null` means the last page). Cursor (keyset) paging means new orders arriving between requests never cause repeats or gaps.

Example:
```bash
curl -s -X POST localhost:8080/api/temples -H 'Content-Type: application/json' -d '{"name":"Guruvayur"}'
curl -s -X POST localhost:8080/api/temples/1/offerings -H 'Content-Type: application/json' \
  -d '{"name":"Pushpanjali","price":30,"active":true}'
curl -s -X POST localhost:8080/api/orders -H 'Content-Type: application/json' -d '{
  "templeId":1,"bookingDate":"2030-01-01","devoteeName":"Lakshmi","devoteePhone":"9876543210",
  "nakshatra":"ROHINI","items":[{"offeringId":1,"quantity":2}]}'
```
`nakshatra` is one of the 27 stars (`ASHWINI` … `REVATI`); `devoteePhone` is a 10-digit Indian mobile number.

## Pull requests
| Problem | PR |
|---|---|
| P1 – Offerings and Orders API | [#5](https://github.com/eaiswarya/tdb-vazhipadu-backend/pull/5) |
| P2 – Order Search | [#6](https://github.com/eaiswarya/tdb-vazhipadu-backend/pull/6) |
| P3 – Daily Limits | [#7](https://github.com/eaiswarya/tdb-vazhipadu-backend/pull/7) |
| P4 – Cancellation and Daily Collection | [#8](https://github.com/eaiswarya/tdb-vazhipadu-backend/pull/8) |

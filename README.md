# PayPulse

A payment authorization service with a Kafka event stream, a PostgreSQL ledger, a Cassandra audit log and a React
dispute dashboard. Java 17, Spring Boot 3.

## What is in the code

* **Authorization engine** (`AuthorizationEngine`). Rule based, first match wins: invalid request, unsupported
  currency, over the hard limit, per-card velocity, high-risk country, large amount (review). Limits are set in
  `application.properties`.
* **Idempotent ledger** (`PaymentService`, `JdbcLedgerRepository`). Each request carries an idempotency key. The key
  is the primary key of the PostgreSQL `ledger` table and the insert is `ON CONFLICT DO NOTHING`, so a retry returns
  the stored decision, writes no second row and publishes no second event.
* **Kafka** (`KafkaEventPublisher`, `AnalyticsConsumer`). Every new decision is published to `payments.decisions`
  (6 partitions) keyed by merchant id, so one merchant's events stay ordered on one partition. A consumer group
  builds per-merchant counters.
* **Cassandra audit log** (`CassandraAuditSink`). Append-only table partitioned by idempotency key. It is off by
  default (`paypulse.audit=log` writes to the application log). Set `paypulse.audit=cassandra` to use it.
* **Dispute dashboard** (`web/`, React + Vite). Submit payments, see merchant counters and the ledger, open a
  dispute from a ledger row, then refund or reject it.

## Run it

```
docker compose up -d          # PostgreSQL, Kafka, Cassandra
mvn spring-boot:run           # API on :8080
cd web && npm install && npm run dev
```

```
curl -X POST localhost:8080/api/payments/authorize -H 'Content-Type: application/json' \
  -d '{"idempotencyKey":"p1","merchantId":"m1","cardToken":"card-1","amount":250.00,"currency":"INR","country":"IN"}'
```

## Tests and CI

`mvn test` runs JUnit tests for the engine rules, idempotency (one ledger row and one event for a repeated key),
analytics counters and the dispute lifecycle. They use an in-memory ledger and do not need Docker. GitHub Actions
runs `mvn test`, packages the jar and builds the web app.

## Limits

* No throughput or latency numbers are claimed. There is no load test in this repo, and the engine's velocity
  window is in memory per instance.
* The Kafka, PostgreSQL and Cassandra code paths are exercised by hand through `docker compose`, not by the
  automated tests.
* Disputes and merchant counters are held in memory and reset on restart.
* This is a demo. It has no authentication and does not talk to any card network.

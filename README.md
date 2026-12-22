# Hofaabasics

A multi-tenant e-commerce platform built as Java 25 / Spring Boot 4 microservices: checkout, payments, inventory, notifications and an audit ledger behind an Envoy edge and an API gateway, wired together with Kafka.

It is a portfolio project, built phase by phase to show how production systems handle the hard parts. Each pattern below was broken on purpose and the result measured, not just implemented.

**Status:** Phases 0–7 are complete (foundation, data, security, edge, caching, events, resilience). The checkout saga (Phase 8) is next.

## Architecture

```mermaid
flowchart LR
    client([Browser / curl]) --> envoy[Envoy :80]
    envoy --> gw[API gateway :8081]
    gw --> order[order-service :8080]
    gw --> sf[storefront-service :8091]
    gw --> pay[payment-service :8082]
    gw --> ins[insights-service :8099]
    order -- "price lookup<br/>(timeout, bulkhead, breaker)" --> sf
    order -- "outbox relay" --> kafka[(Kafka<br/>orders.events)]
    kafka --> pay
    kafka --> inv[inventory-service :8094]
    kafka --> notif[notification-service :8098]
    kafka --> ins
    pay -- "charge<br/>(timeout, retry, breaker, bulkhead)" --> psp[Card provider<br/>WireMock locally]
    notif --> mail[Mailpit]
    kc[Keycloak :8180] -. "JWT" .-> gw
    order --- pg[(Postgres<br/>one database per service)]
    sf --- mongo[(MongoDB catalog)]
    sf --- redis[(Redis cache and cart)]
```

Every service is hexagonal inside (domain, ports, adapters) and shares one `platform-starter` for security, error handling, Kafka error policy, outbox, scheduling, retention, auditing and resilience logging.

## Services

| Service | Port | Owns | Notes |
| --- | --- | --- | --- |
| gateway | 8081 | routing, rate limits | Spring Cloud Gateway behind Envoy |
| order-service | 8080 | orders, outbox | publishes `OrderPlaced` through the transactional outbox |
| storefront-service | 8091 | catalog (MongoDB), prices (Postgres), carts (Redis) | cache-aside with Redis |
| payment-service | 8082 | payments | charges a card provider; `DEFERRED` + retry job when it is unreachable |
| inventory-service | 8094 | stock | idempotent consumer (`processed_event`) |
| notification-service | 8098 | emails | Redis-based de-duplication, Mailpit locally |
| insights-service | 8099 | audit ledger | append-only, hash-chained per shop, imports Keycloak events |
| shipping-service | 8097 | shipments | (Phase 8) |

## Patterns, and how each was proven

| Pattern | Where | Proven by |
| --- | --- | --- |
| Database per service, Flyway | every service | `ConstraintNamesIT`: named constraints and standard audit columns |
| OAuth2 / JWT with Keycloak | gateway and services | Keycloak realm managed by Terraform; other customers' orders are 404, not 403 |
| Transactional outbox | order, storefront | Kafka stopped: checkout still returns 201, the event arrives when Kafka returns (`DualWriteIT`) |
| Idempotency key | order API, payment provider | a retried request returns the same order; a redelivered event charges once |
| Competing consumers | notification | two instances split the partitions and the emails |
| Dead-letter queue + replay | all Kafka consumers | bad events reach `<topic>.dlq`; each failed attempt logs `WARN`, each give-up logs `ERROR` |
| Scheduled jobs with ShedLock | order, inventory, insights, payment | one instance runs each job; `hofaa_job_*` metrics |
| Audit hash chain | insights | tampering breaks the chain; nightly verification from a checkpoint |
| Timeouts | every outbound call | a 30 s provider is cut at 5 s (table below) |
| Retry with backoff and jitter | payment → provider | a single 503 is absorbed in about 200 ms |
| Circuit breaker | payment → provider, order → storefront | 5 provider calls instead of 36 during an outage; open, half-open, closed |
| Bulkhead | order → storefront, payment → provider | at 1 slot, 19 of 20 checkouts refused fast with 503; at 10 slots, 20 of 20 served |
| Graceful degradation | payment | provider down → payment `DEFERRED`, no dead letter; the retry job charges it when the provider returns |
| Resilience tests | payment | `ProviderResilienceIT`: WireMock pins retry, timeout, breaker, bulkhead and the 400 path |

## Timeouts

Inner timeouts are shorter than outer ones, so the slow service fails first, with its own error.

| Hop | Connect | Waits at most |
| --- | --- | --- |
| Client → Envoy | n/a | headers 5 s, idle 15 s |
| Envoy → gateway | 2 s | 10 s |
| Gateway → services | 1 s | 5 s |
| Order → storefront | 1 s | 2 s |
| Payment → card provider | 1 s | 5 s (runs from Kafka, outside any request) |
| Service → its database pool | 2 s | n/a |
| Storefront → Redis | 500 ms | 500 ms |
| Order → Kafka | n/a | request 5 s, delivery 10 s |

## Tech stack

Java 25 (virtual threads), Spring Boot 4.2, Spring Cloud Gateway, Spring Data JPA and JDBC, Flyway, PostgreSQL, MongoDB, Redis, Apache Kafka, Keycloak, Envoy, Resilience4j, ShedLock, Micrometer / Prometheus, Terraform, Docker Compose, Testcontainers, WireMock, ArchUnit, JUnit 5, Mockito, GitHub Actions, gitleaks.

## Running it locally

Prerequisites: Java 25, Docker (on Windows, Docker Desktop with WSL 2), and about 8 GB of free memory.

No passwords or tokens live in the repository. Local secrets come from `infra/local/.env`, which is not committed.

```bash
# 1. Infrastructure: Postgres, MongoDB, Redis, Kafka, Keycloak, Envoy, Mailpit, WireMock
docker compose -f infra/local/docker-compose.yml up -d

# 2. Keycloak realm, clients and roles (Terraform)
scripts/tf-local.sh apply

# 3. Build once and start the services (logs in logs/<service>.log)
scripts/run-all.sh gateway storefront-service order-service payment-service

# 4. Place an order as the demo customer
source scripts/token.sh alice
curl -X POST http://localhost/api/orders \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -H "Idempotency-Key: $(cat /proc/sys/kernel/random/uuid)" \
  -d '{"lines":[{"sku":"MOU-001","quantity":1}]}'

# Stop everything
scripts/stop-all.sh
```

Useful local UIs: Kafka UI, Mailpit at http://localhost:8025, Keycloak at http://localhost:8180.

## Tests

```bash
./mvnw verify          # every module: unit tests, then integration tests with Testcontainers
```

CI runs the same command on every push (GitHub Actions).

## Roadmap

| Phase | Topic | Status |
| --- | --- | --- |
| 0–2 | Workspace, services, data layer | done |
| 3 | Security with Keycloak | done |
| 4 | Edge: Envoy, gateway, correlation ID, rate limiting | done |
| 5 | Cache-aside with Redis | done |
| 6 | Events: Kafka, outbox, idempotency, DLQ, jobs, retention, audit | done |
| 7 | Resilience: timeouts, retry, circuit breaker, bulkhead, degradation | done |
| 8 | Checkout saga | next |
| 9 | CQRS read model and load leveling | planned |
| 10–11 | Service contracts, Angular storefront and admin | planned |
| 12 | Observability: metrics, logs, traces, alerts | planned |
| 13 | Testing and load testing | planned |
| 14–15 | Kubernetes, CI/CD with Argo CD | planned |
| S1–S4 | Multi-tenancy, plans, delivery partners, support | planned |

# Scheduled jobs

Every job: `@Scheduled` with an explicit `zone` for cron, `@SchedulerLock`, idempotent, in batches with a time budget,
and a boxed or void return type. `JobRules` (platform-test) enforces the first three in each service's `JobRulesTest`.
Every locked job reports `hofaa_job_last_success_timestamp_seconds{job}` and `hofaa_job_items_total{job}` automatically
(`JobMetricsAspect`); one alert covers them all (Phase 12): `time() - hofaa_job_last_success_timestamp_seconds > 2 * interval`.
`/actuator/scheduledtasks` (platform-root) lists what a service has scheduled: check it after every deploy.

| Job | Lock name | Service | When | Tool | Status |
|---|---|---|---|---|---|
| Outbox relay | `outboxRelay` | every service with an outbox (order, storefront) | every 500 ms | `@Scheduled` + ShedLock, `SKIP LOCKED` | built (6.5, 6.11c) |
| Idempotency key cleanup | `idempotencyKeyCleanup` | order-service | hourly at :17 UTC | ShedLock | built (6.10) |
| Audit chain check | `auditChainCheck` | insights-service (audit) | 03:23 UTC nightly | ShedLock | built (6.11d) |
| Keycloak event import | `keycloakEventImport` | insights-service (audit) | every minute | ShedLock | built (6.11d) |
| Saga timeouts, deferred payments, webhook reconciliation | | order-service, payment-service | every 10 s to 10 min | ShedLock | Phase 7+ |
| Refresh `sales_daily` | | insights-service (reporting) | every 5 min | ShedLock | Phase 11 |
| Low-stock check, daily sales email | | insights-service (reporting) | 07:00 America/Toronto | ShedLock | Phase 11 |
| Shop-defined report emails | | insights-service (reporting) | per shop | db-scheduler | Phase 11 |
| Abandoned-cart reminder (opt-in only) | | storefront-service (cart) → notification-service | every 15 min, carts idle 24 h | ShedLock | later |
| Carrier tracking poll (carriers without webhooks) | | shipping-service | every 15 min | ShedLock | Phase S3 |
| Retention purge, partition maintenance | | every service | 03:15 UTC nightly | ShedLock | Step 6.13 |
| Trial expiry and renewal reminders | | tenant-service | per shop | db-scheduler | Phase S2 |

Never schedule a daily job between 02:00 and 03:00 local time: on the spring-forward day that hour does not exist,
and in autumn it happens twice. Purges run in UTC.
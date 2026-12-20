# Data retention

What we keep, for how long, and what happens after. Every row is implemented by the mechanism named; a legal hold on a
shop or a customer stops every purge for them until it is lifted (from Phase S1, when shops and customers exist).

| Data | Keep | Then | Mechanism | Status |
|---|---|---|---|---|
| Orders, payments, shipments | 6 years after the end of the tax year (CRA rule) | Anonymize: drop name and address, keep amounts and SKUs | Batched job in order-service, publishes `OrderAnonymized` | Phase S1 |
| Audit trail | 7 years | Drop the monthly partition | Partition maintenance job (insights) | built (6.13b) |
| Soft-deleted products, prices, promotions | 90 days after deletion | Hard delete; Envers history stays 2 years | `RetentionJob` rule | later |
| Closed customer accounts | 30 days grace | Erase personal data (crypto-shredding in Phase 34) | Batched job | Phase S1 |
| Carts | 30 days after the last change | Gone | Redis `EXPIRE` on every write | with the cart |
| Idempotency keys | 24 hours | Gone | `IdempotencyKeyCleanupJob` (Step 6.10) | built |
| `processed_event` rows | 14 days (longer than Kafka's 7, so a redelivery is still caught) | Gone | `RetentionJob` rule | built (6.13b) |
| Published outbox rows | 7 days | Gone | `RetentionJob` rule | built (6.13a) |
| Kafka topics | 7 days; DLQ 30 days; `audit.events` 30 days | Gone | `retention.ms` per topic (Terraform) | built |
| Report export files | 7 days | Gone | Object storage lifecycle rule | Step 11.14 |
| In-app notifications, notification log | 90 days | Gone | `RetentionJob` rule | later |
| Logs, traces, metrics | 30, 7 and 15 days | Gone | Loki, Tempo and Prometheus retention | Phase 12 |
| Backups | 35 days | Gone | CloudNativePG retention policy | Step 14.8 |
| A cancelled shop's data | 90 days after cancellation | Delete the tenant everywhere | Tenant offboarding | Phase S2 |
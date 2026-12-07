# Audit trail

From the build guide: Phase 6. Events: Kafka, outbox, idempotency key, competing consumers, dead letter queue → Step 6.11 The audit trail: insights-service.

```mermaid
sequenceDiagram
  autonumber
  actor A as Admin
  participant P as payment-service
  participant DB as payment DB
  participant K as Kafka audit.events
  participant AU as insights-service (audit)
  A->>P: POST refund
  P->>DB: BEGIN; update payment; insert outbox(PaymentRefunded); insert outbox(AuditRecorded); COMMIT
  P-->>A: 200
  DB-->>K: outbox relay publishes both rows
  K->>AU: AuditRecorded (key = tenantId)
  AU->>AU: dedupe by eventId, hash = sha256(prev_hash + entry), insert
```

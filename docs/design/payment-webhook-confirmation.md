# Asynchronous payment confirmation with webhooks

From the build guide: Phase 8. Checkout saga → Step 8.8 Asynchronous payment confirmation with webhooks.

```mermaid
sequenceDiagram
  autonumber
  participant P as payment-service
  participant PSP as Payment provider
  participant G as Gateway
  participant DB as payment DB
  participant J as Inbox job (ShedLock)
  P->>PSP: POST /v1/charges, Idempotency-Key = orderId
  PSP-->>P: status pending
  PSP->>G: POST /api/webhooks/payments with Provider-Signature
  G->>P: Forward the raw body
  P->>P: Verify the HMAC on the raw bytes and the timestamp
  P->>DB: INSERT into the inbox ON CONFLICT DO NOTHING
  P-->>PSP: 200, even for a duplicate
  J->>DB: Read unprocessed inbox rows
  J->>J: Apply only allowed transitions (PENDING to SUCCEEDED or FAILED)
  J->>DB: Update the payment and write outbox PaymentSucceeded (one transaction)
  Note over J,PSP: Missing webhook: every 10 minutes, ask the provider about payments PENDING for over 5 minutes
```

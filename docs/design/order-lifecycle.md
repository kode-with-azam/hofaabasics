# Order lifecycle

From the build guide: Phase 1. Six services, one platform starter, hexagonal inside each → Step 1.3 Write the domain without frameworks.

```mermaid
stateDiagram-v2
  [*] --> PENDING: place
  PENDING --> CONFIRMED: saga completed, payment authorized (Phases 8, 8.9)
  PENDING --> CANCELLED: out of stock, payment failed or timeout
  PENDING --> ON_HOLD: burst rule (Phase 26)
  ON_HOLD --> PENDING: released by an admin
  ON_HOLD --> CANCELLED: rejected by an admin
  CONFIRMED --> CANCELLED: cancelled before fulfilment (hold voided)
  CONFIRMED --> PAYMENT_ACTION_REQUIRED: capture failed or hold expired (Step 8.9)
  PAYMENT_ACTION_REQUIRED --> CONFIRMED: customer authorized again
  PAYMENT_ACTION_REQUIRED --> CANCELLED: no action in time
  CONFIRMED --> SHIPPED: captured, then ShipmentCreated (Phase S3, automated in Phase 21)
  CONFIRMED --> SHIPPING_FAILED: ShipmentFailed
  SHIPPING_FAILED --> REFUNDED: PaymentRefunded (or the hold is voided)
  SHIPPED --> DELIVERED: ShipmentDelivered (Phase S3)
  DELIVERED --> [*]
  CANCELLED --> [*]
  REFUNDED --> [*]
```

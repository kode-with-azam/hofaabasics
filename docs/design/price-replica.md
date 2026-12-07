# Price replica in order-service

From the build guide: Phase 22. Price replica and the cost of microservices → Step 22.2 Build the replica in order-service.

```mermaid
sequenceDiagram
  autonumber
  actor A as Admin
  participant PR as storefront-service (pricing)
  participant K as Kafka pricing.events
  participant OS as order-service
  participant DB as orders.product_price
  A->>PR: PUT /api/admin/prices/LAP-001
  PR->>PR: Update the price and write outbox PriceChanged version 7
  PR->>K: PriceChanged version 7
  K->>OS: PriceChanged version 7
  OS->>DB: Upsert only where the stored version is lower than 7
  Note over OS,DB: Checkout reads this table through ReplicaPriceLookup, so it works while storefront-service is down
```

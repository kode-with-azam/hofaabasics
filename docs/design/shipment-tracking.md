# Tracking to the door

From the build guide: Phase S3. Delivery partners: Canada Post, UPS, Uber Direct, Instacart → Step S3.6 Track to the door.

```mermaid
sequenceDiagram
  autonumber
  actor S as Shopper
  actor A as Shop admin
  participant SH as shipping-service
  participant P as Partner API
  participant K as Kafka shipping.events
  S->>SH: POST /api/shipping/quotes (via gateway)
  SH->>P: quote (parallel, 2 s budget)
  P-->>SH: rates
  SH-->>S: options with quote IDs
  A->>SH: Fulfil order 8f3c (quote Q)
  SH->>P: book with external reference 8f3c
  P-->>SH: label or courier, tracking ID
  SH->>K: ShipmentCreated
  P->>SH: webhook: OUT_FOR_DELIVERY (or the polling job)
  SH->>K: ShipmentStatusChanged
  K-->>S: SMS or push via notification-service
```

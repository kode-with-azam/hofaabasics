# Shipment states (all delivery partners)

From the build guide: Phase S3. Delivery partners: Canada Post, UPS, Uber Direct, Instacart → Step S3.2 One port, many partners.

```mermaid
stateDiagram-v2
  [*] --> BOOKED
  BOOKED --> AWAITING_PICKUP
  AWAITING_PICKUP --> COURIER_ASSIGNED: on-demand partners
  COURIER_ASSIGNED --> PICKED_UP
  AWAITING_PICKUP --> PICKED_UP: carriers
  PICKED_UP --> IN_TRANSIT
  IN_TRANSIT --> OUT_FOR_DELIVERY
  OUT_FOR_DELIVERY --> DELIVERED
  IN_TRANSIT --> EXCEPTION
  OUT_FOR_DELIVERY --> EXCEPTION
  EXCEPTION --> IN_TRANSIT: resolved
  EXCEPTION --> RETURNED
  BOOKED --> CANCELLED
  DELIVERED --> [*]
  RETURNED --> [*]
  CANCELLED --> [*]
```

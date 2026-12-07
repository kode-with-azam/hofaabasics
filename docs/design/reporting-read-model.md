# Reporting read model

From the build guide: Phase 11. Angular storefront and admin back office → Step 11.8 The reporting module: a read model for the business.

```mermaid
flowchart LR
  OS[order-service] -->|orders.events| K[(Kafka)]
  PS[payment-service] -->|payment.events| K
  IS[inventory-service] -->|inventory.events| K
  PR[storefront-service pricing] -->|pricing.events| K
  K --> RP[insights-service reporting projector]
  RP --> RDB[(insights DB, reporting schema: sales_fact, stock_level)]
  RDB --> MV[sales_daily view, refreshed every 5 minutes]
  MV --> API[Report APIs under /api/admin/reports]
  RDB --> API
  API --> UI[Angular admin dashboard]
  RP -->|StockLow, DailySalesReportReady| K2[(reporting.alerts)]
  K2 --> NS[notification-service]
  NS --> MAIL[Admin email]
```

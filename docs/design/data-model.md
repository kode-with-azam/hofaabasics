# Data model per service

From the build guide: Phase 2. Data layer: Postgres, Flyway, JPA and MongoDB → Step 2.2 Write the first migrations.

```mermaid
erDiagram
  ORDERS ||--|{ ORDER_LINES : "order-service"
  ORDERS {
    uuid id PK
    string customer_id
    string status
    bigint total_cents
    bigint version
    timestamptz created_at
  }
  ORDER_LINES {
    uuid id PK
    uuid order_id FK
    string sku
    int quantity
    bigint unit_cents
  }
  STOCK ||--o{ RESERVATION : "inventory-service"
  STOCK {
    string sku PK
    int available
    int reserved
    bigint version
  }
  RESERVATION {
    uuid order_id PK
    string sku PK
    int quantity
    string status
  }
  PAYMENT {
    uuid id PK
    uuid order_id UK
    bigint amount_cents
    string status
    string provider_ref
  }
  PRICE {
    string sku PK
    bigint list_cents
    bigint sale_cents
    bigint version
  }
  CUSTOMER {
    string id PK
    string display_name
    string email
    jsonb default_address
  }
```

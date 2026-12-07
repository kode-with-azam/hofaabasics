# Resolving the shop at the edge

From the build guide: Phase S1. Multi-tenancy → Step S1.3 Resolve the shop at the edge.

```mermaid
sequenceDiagram
  autonumber
  participant B as Browser (joes-bakery.localhost)
  participant E as Envoy
  participant G as Gateway
  participant T as tenant-service
  participant S as storefront-service
  B->>E: GET /api/products  Host: joes-bakery.localhost
  E->>G: forward, Host kept
  G->>T: by-host (only on a cache miss)
  T-->>G: joes-bakery, ACTIVE, realm shop-joes-bakery
  G->>G: drop client X-Tenant-Id; set X-Tenant-Id: joes-bakery; token realm must match
  G->>S: GET /api/products  X-Tenant-Id: joes-bakery
  S->>S: TenantContext = joes-bakery; Hibernate and RLS filter every query
  S-->>B: only Joe's products
```

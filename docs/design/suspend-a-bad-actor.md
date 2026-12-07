# Suspending a bad actor

From the build guide: Phase S4. Complaints, support and account suspension → Step S4.4 Suspend a bad actor.

```mermaid
sequenceDiagram
  autonumber
  actor A as Tenant admin
  participant T as tenant-service
  participant KC as Keycloak (shop realm)
  participant R as Redis
  participant BUS as Kafka tenant.events
  participant G as Gateway
  actor U as Suspended user
  A->>T: POST /api/admin/users/u-77/suspension (ABUSE, until 2027-01-31)
  T->>T: check: same shop, target not a tenant admin, save, audit
  T->>KC: disable user, log out all sessions
  T->>R: SET t:joes-bakery:suspended:u-77
  T->>BUS: UserSuspended
  U->>G: GET /api/orders with a token issued 2 minutes ago
  G->>R: suspended? (cached 30 s)
  G-->>U: 403 ACCOUNT_SUSPENDED
```

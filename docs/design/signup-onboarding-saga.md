# Self-service signup: the onboarding saga

From the build guide: Phase S2. Plans, subscriptions, branding and onboarding → Step S2.3 Self-service signup: the onboarding saga.

```mermaid
sequenceDiagram
  autonumber
  actor O as Shop owner
  participant T as tenant-service
  participant K as Keycloak admin API
  participant BUS as Kafka tenant.events
  participant SV as Every service
  participant N as notification-service
  O->>T: POST /api/signup (shop name, slug, email)
  T->>T: reserve slug (unique), saga row STARTED
  T->>K: create realm shop-joes-bakery from the template
  T->>K: create owner user, role tenant-admin, required action VERIFY_EMAIL
  T->>T: tenant TRIAL, trial_ends_at = now + 14 days, outbox TenantCreated
  T-->>O: 202 with the new shop URL
  BUS->>SV: TenantCreated
  SV->>SV: create defaults (categories, tax settings, notification templates)
  BUS->>N: TenantCreated
  N->>O: welcome email with the admin link
  Note over T,K: failure after the realm exists: delete realm, release slug, saga FAILED
```

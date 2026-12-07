# Shop subscription states

From the build guide: Phase S2. Plans, subscriptions, branding and onboarding → Step S2.2 Subscriptions with Stripe Billing.

```mermaid
stateDiagram-v2
  [*] --> TRIAL: signup
  TRIAL --> ACTIVE: checkout.session.completed
  TRIAL --> SUSPENDED: trial ended, no payment method
  ACTIVE --> PAST_DUE: invoice.payment_failed
  PAST_DUE --> ACTIVE: invoice.paid
  PAST_DUE --> SUSPENDED: 7 days of grace passed
  SUSPENDED --> ACTIVE: invoice.paid
  ACTIVE --> CANCELLED: customer.subscription.deleted
  SUSPENDED --> CANCELLED: 30 days suspended
  CANCELLED --> [*]: data deleted after 90 days (Step S2.7)
```

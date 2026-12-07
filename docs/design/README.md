# Design diagrams

Every diagram from the build guide, one file each. GitHub draws them; in Cursor, open one and press Ctrl+Shift+V (with the *Markdown Preview Mermaid Support* extension).

| Diagram | Guide section |
| --- | --- |
| [System context](system-context.md) | 2. Architecture and pattern map → High-level design: system context |
| [order-service low-level design](order-service-classes.md) | Phase 1. Six services, one platform starter, hexagonal inside each → Step 1.2 The platform starter and the hexagonal layout |
| [Order lifecycle](order-lifecycle.md) | Phase 1. Six services, one platform starter, hexagonal inside each → Step 1.3 Write the domain without frameworks |
| [Data model per service](data-model.md) | Phase 2. Data layer: Postgres, Flyway, JPA and MongoDB → Step 2.2 Write the first migrations |
| [Browser login and the first API call](login-and-first-api-call.md) | Phase 3. Security with Keycloak → Step 3.2 Make every service a resource server |
| [One request through the edge](request-through-the-edge.md) | Phase 4. Edge: Envoy, API gateway, correlation ID, rate limiting → Step 4.4 Envoy in front (and why not NGINX) |
| [Cache aside](cache-aside.md) | Phase 5. Cache aside with Redis → How cache aside works |
| [Outbox: from order to Kafka](outbox-flow.md) | Phase 6. Events: Kafka, outbox, idempotency key, competing consumers, dead letter queue → Step 6.5 Outbox relay (publishes the rows) |
| [Idempotency key on the payment API](payment-idempotency.md) | Phase 6. Events: Kafka, outbox, idempotency key, competing consumers, dead letter queue → Step 6.6 Idempotency key on the HTTP API |
| [Audit trail](audit-trail.md) | Phase 6. Events: Kafka, outbox, idempotency key, competing consumers, dead letter queue → Step 6.11 The audit trail: insights-service |
| [Inside one charge: the payment adapter's resilience](payment-adapter-resilience.md) | Phase 7. Resilience: timeouts, retry + backoff, circuit breaker, bulkhead, graceful degradation → Step 7.6 Put them together in the payment adapter |
| [Checkout saga: happy path](checkout-saga-happy-path.md) | Phase 8. Checkout saga → Step 8.2 Steps and compensations |
| [Checkout saga: payment declined, with compensation](checkout-saga-payment-declined.md) | Phase 8. Checkout saga → Step 8.2 Steps and compensations |
| [Checkout saga states](checkout-saga-states.md) | Phase 8. Checkout saga → Step 8.3 Saga state table |
| [Asynchronous payment confirmation with webhooks](payment-webhook-confirmation.md) | Phase 8. Checkout saga → Step 8.8 Asynchronous payment confirmation with webhooks |
| [Authorize now, capture on fulfilment](authorize-then-capture.md) | Phase 8. Checkout saga → Step 8.9 Authorize now, capture on fulfilment |
| [Orders query from the read model](orders-query-read-model.md) | Phase 9. CQRS read model and load leveling → Step 9.3 Query endpoint |
| [Accept, queue, process (load leveling)](load-leveling-queue.md) | Phase 9. CQRS read model and load leveling → Step 9.5 Accept, queue, process |
| [Reporting read model](reporting-read-model.md) | Phase 11. Angular storefront and admin back office → Step 11.8 The reporting module: a read model for the business |
| [Kubernetes deployment](kubernetes-deployment.md) | Phase 14. Docker images and Kubernetes → Done when |
| [CI/CD pipeline](ci-cd-pipeline.md) | Phase 15. CI/CD with GitHub Actions and Argo CD → Step 15.2 CI workflow |
| [Resolving the shop at the edge](shop-resolved-at-edge.md) | Phase S1. Multi-tenancy → Step S1.3 Resolve the shop at the edge |
| [Shop subscription states](subscription-states.md) | Phase S2. Plans, subscriptions, branding and onboarding → Step S2.2 Subscriptions with Stripe Billing |
| [Self-service signup: the onboarding saga](signup-onboarding-saga.md) | Phase S2. Plans, subscriptions, branding and onboarding → Step S2.3 Self-service signup: the onboarding saga |
| [Shipment states (all delivery partners)](shipment-states.md) | Phase S3. Delivery partners: Canada Post, UPS, Uber Direct, Instacart → Step S3.2 One port, many partners |
| [Tracking to the door](shipment-tracking.md) | Phase S3. Delivery partners: Canada Post, UPS, Uber Direct, Instacart → Step S3.6 Track to the door |
| [Complaint states](complaint-states.md) | Phase S4. Complaints, support and account suspension → Step S4.1 The support module in order-service |
| [The shop's support inbox](shop-support-inbox.md) | Phase S4. Complaints, support and account suspension → Step S4.3 The shop's support inbox |
| [Suspending a bad actor](suspend-a-bad-actor.md) | Phase S4. Complaints, support and account suspension → Step S4.4 Suspend a bad actor |
| [Choreographed shipping saga](choreographed-shipping-saga.md) | Phase 21. Choreographed shipping saga → Step 21.2 Who reacts to what |
| [Price replica in order-service](price-replica.md) | Phase 22. Price replica and the cost of microservices → Step 22.2 Build the replica in order-service |

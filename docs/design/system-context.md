# System context

From the build guide: 2. Architecture and pattern map → High-level design: system context.

```mermaid
flowchart LR
  shopper([Shopper]) -->|HTTPS| web[Angular storefront, branded per shop]
  admin([Shop admin]) -->|HTTPS| adminui[Angular admin area]
  operator([Hofaabasics operator]) -->|HTTPS| console[Platform console]
  web --> edge[Envoy or Envoy Gateway + WAF]
  adminui --> edge
  console --> edge
  edge --> files[Caddy: Angular files]
  edge --> gw[Spring Cloud Gateway: shop from host name]
  gw --> svcs[[8 services, some with modules inside]]
  web -. login .-> kc[Keycloak: one realm per shop]
  adminui -. login .-> kc
  gw -. validates JWT .-> kc
  svcs <--> kafka[(Kafka)]
  svcs --> stores[(7 Postgres databases, MongoDB, Redis, Elasticsearch)]
  svcs -->|charges and refunds| psp[Payment provider]
  svcs -->|subscriptions| stripe[Stripe Billing]
  svcs -->|rates, labels, couriers| partners[Canada Post, UPS, Uber Direct, Instacart]
  svcs -->|email, SMS, push| msg[SMTP, Twilio, browser push services]
  svcs -->|signed webhooks| shopsys[Shops' own systems]
  psp -->|webhooks| gw
  stripe -->|webhooks| gw
  partners -->|tracking webhooks| gw
  ops([Engineers]) --> obs[Grafana, Prometheus, Loki, Tempo]
  svcs -. telemetry .-> obs
```

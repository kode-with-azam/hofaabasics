# Kubernetes deployment

From the build guide: Phase 14. Docker images and Kubernetes → Done when.

```mermaid
flowchart TB
  user([Shoppers and admins]) --> envoy
  subgraph cluster[Kubernetes cluster]
    subgraph egns[namespace envoy-gateway-system]
      envoy[Envoy Gateway + WAF]
    end
    subgraph appns[namespace hofaabasics]
      fe[frontend pods: Caddy + Angular]
      gw[gateway pods, HPA 2 to 6]
      svc[14 service Deployments, each with its own ServiceAccount and autoscaler]
      worker[order-service-worker, KEDA on Kafka lag]
    end
    subgraph datans[data, run by operators]
      pg[(CloudNativePG: one cluster per service database)]
      mongo[(MongoDB)]
      redis[(Redis)]
      kafka[(Strimzi Kafka)]
      kc[Keycloak]
    end
    subgraph monns[namespace monitoring]
      obs[Prometheus, Grafana, Loki, Tempo]
    end
  end
  envoy --> fe
  envoy --> gw
  gw --> svc
  svc --> pg
  svc --> mongo
  svc --> redis
  svc <--> kafka
  worker <--> kafka
  gw -.-> kc
  svc -.-> obs
```

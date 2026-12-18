#!/usr/bin/env bash
# Drill only: puts N OrderPlaced events for SKU DRILL-001 straight onto orders.events (no order-service involved).
# Usage: scripts/drill-orders.sh [count]      Example: scripts/drill-orders.sh 3000
set -euo pipefail
root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
n="${1:-60}"
now=$(date -u +%FT%TZ)

for ((i = 1; i <= n; i++)); do
  order=$(cat /proc/sys/kernel/random/uuid)
  event=$(cat /proc/sys/kernel/random/uuid)
  # key|value: the key (the order id) picks the partition, exactly as the outbox relay does
  printf '%s|{"eventId":"%s","eventType":"OrderPlaced","version":1,"occurredAt":"%s","aggregateId":"%s","payload":{"orderId":"%s","customerId":"00000000-0000-0000-0000-000000000000","currency":"CAD","totalCents":100,"lines":[{"sku":"DRILL-001","quantity":1,"unitPriceCents":100}]}}\n' \
    "$order" "$event" "$now" "$order" "$order"
done | docker compose -f "$root/infra/local/docker-compose.yml" exec -T kafka \
  /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 --topic orders.events \
  --producer-property enable.idempotence=true --producer-property retries=2147483647 --producer-property delivery.timeout.ms=180000 \
  --property parse.key=true --property key.separator='|'

echo "Sent $n drill events for DRILL-001"
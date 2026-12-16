#!/usr/bin/env bash
# Show which services and containers are running.
# Usage: scripts/status.sh
root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

printf "%-22s %-6s %s\n" SERVICE PORT STATUS
while read -r name port; do
  code=$(curl -s -o /dev/null -w "%{http_code}" --max-time 2 "http://localhost:$port/actuator/health")
  case "$code" in
    200) state="up" ;;
    000) state="down" ;;                       # nothing answered on that port
    *)   state="unhealthy (HTTP $code)" ;;     # running, but e.g. its database is unreachable
  esac
  printf "%-22s %-6s %s\n" "$name" "$port" "$state"
done <<'EOF'
gateway 8081
order-service 8080
storefront-service 8091
inventory-service 8094
payment-service 8082
shipping-service 8097
notification-service 8098
EOF

echo
docker compose -f "$root/infra/local/docker-compose.yml" ps --format "table {{.Service}}\t{{.State}}\t{{.Status}}"
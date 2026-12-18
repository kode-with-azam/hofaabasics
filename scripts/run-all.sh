#!/usr/bin/env bash
# Build once, then start services one at a time: each starts only after the previous one is up.
# Logs: logs/<service>.log     Stop: scripts/stop-all.sh
# Usage:   scripts/run-all.sh [service-folder ...]      (default: every folder in services/)
# Example: scripts/run-all.sh inventory-service storefront-service order-service
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$root"
mkdir -p logs

if (( $# )); then services=("$@"); else mapfile -t services < <(ls services); fi

modules=$(printf 'services/%s,' "${services[@]}"); modules=${modules%,}
echo "Building ${services[*]} (one Maven run, tests skipped)..."
./mvnw -q -B -DskipTests package -pl "$modules" -am

for svc in "${services[@]}"; do
  pidfile="logs/$svc.pid"
  log="logs/$svc.log"
  if [[ -f "$pidfile" ]] && kill -0 "$(cat "$pidfile")" 2>/dev/null; then
    echo "$svc is already running (pid $(cat "$pidfile"))"
    continue
  fi
  nohup scripts/run-local.sh "$svc" > "$log" 2>&1 &
  echo $! > "$pidfile"
  printf 'Starting %-24s' "$svc"
  for (( waited = 0; ; waited += 2 )); do
    if grep -qE 'Started .+ in [0-9.]+ seconds' "$log"; then echo " up after ${waited}s"; break; fi
    if ! kill -0 "$(cat "$pidfile")" 2>/dev/null; then
      echo " FAILED. Last lines of $log:"; tail -n 15 "$log"; rm -f "$pidfile"; exit 1
    fi
    if (( waited >= 180 )); then echo " not up after 180 s; see $log"; exit 1; fi
    sleep 2
  done
done
echo "All up. Follow a log: tail -f logs/<service>.log    Stop all: scripts/stop-all.sh"
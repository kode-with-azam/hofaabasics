#!/usr/bin/env bash
# Stop every service that scripts/run-all.sh started (graceful: Spring finishes in-flight work first).
set -uo pipefail
root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
shopt -s nullglob
for pidfile in "$root"/logs/*.pid; do
  svc=$(basename "$pidfile" .pid)
  pid=$(cat "$pidfile")
  if kill "$pid" 2>/dev/null; then echo "Stopping $svc (pid $pid)"; fi
  rm -f "$pidfile"
done
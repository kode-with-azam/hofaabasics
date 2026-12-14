#!/usr/bin/env bash
# Start one service with the local secrets loaded.
# Usage:  scripts/run-local.sh <service-folder> [extra Maven arguments]
# Example: scripts/run-local.sh storefront-service
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
svc="${1:?Usage: scripts/run-local.sh <service-folder>, for example storefront-service}"
shift

if [[ ! -d "$root/services/$svc" ]]; then
  echo "No such service: services/$svc. Available:" >&2
  ls "$root/services" >&2
  exit 1
fi

envfile="$root/infra/local/.env"
if [[ ! -f "$envfile" ]]; then
  echo "Missing $envfile. Create it with scripts/gen-local-secrets.sh" >&2
  exit 1
fi

set -a; source "$envfile"; set +a     # export every NAME=value from .env to the service
cd "$root"
exec ./mvnw -pl "services/$svc" spring-boot:run "$@"
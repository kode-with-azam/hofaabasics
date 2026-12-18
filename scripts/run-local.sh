#!/usr/bin/env bash
# Start one service from its built jar, with the local secrets loaded and small-laptop JVM settings.
# Usage:   scripts/run-local.sh [--build] <service-folder> [extra app arguments]
# Example: scripts/run-local.sh storefront-service
#          scripts/run-local.sh --build order-service    # force a rebuild (e.g. after changing platform-starter)
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
build=false
if [[ "${1:-}" == "--build" ]]; then build=true; shift; fi
svc="${1:?Usage: scripts/run-local.sh [--build] <service-folder>, for example storefront-service}"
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

# The runnable jar Spring Boot builds in target/ (not the -sources/-tests jars)
find_jar() { ls "$root/services/$svc"/target/*.jar 2>/dev/null | grep -Ev '(sources|tests|javadoc)\.jar$' | head -n 1 || true; }

jar="$(find_jar)"
if [[ -n "$jar" && -n "$(find "$root/services/$svc/src/main" -newer "$jar" -print -quit)" ]]; then
  echo "Sources changed since $(basename "$jar") was built; rebuilding." >&2
  build=true
fi
if $build || [[ -z "$jar" ]]; then
  (cd "$root" && ./mvnw -q -B -DskipTests package -pl "services/$svc" -am)
  jar="$(find_jar)"
  touch "$jar"     # mark it as fresh even when Maven had nothing new to write
fi

# Local-only JVM limits; override by exporting LOCAL_JAVA_OPTS. Never used in CI or production.
#   -Xmx384m                    heap cap, instead of a quarter of all RAM per service
#   -XX:ActiveProcessorCount=2  size thread pools as if there were 2 cores, not 4
#   -XX:TieredStopAtLevel=1     quick JIT only: much less CPU while starting
#   -XX:+UseSerialGC            one garbage-collector thread
: "${LOCAL_JAVA_OPTS:=-Xmx384m -Xss512k -XX:ActiveProcessorCount=2 -XX:TieredStopAtLevel=1 -XX:+UseSerialGC}"

set -a; source "$envfile"; set +a     # export every NAME=value from .env to the service
cd "$root/services/$svc"              # same working directory spring-boot:run used
exec java $LOCAL_JAVA_OPTS -jar "$jar" "$@"
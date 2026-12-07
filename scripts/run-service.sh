#!/usr/bin/env bash
set -euo pipefail
set -a; . infra/local/.env; set +a        # export every variable to the child process only
./mvnw -q -pl "services/$1" spring-boot:run -Dspring-boot.run.jvmArguments="-Xmx384m -XX:+UseSerialGC"

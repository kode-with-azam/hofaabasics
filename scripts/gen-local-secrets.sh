#!/usr/bin/env bash
set -euo pipefail
out=infra/local/.env
[ -f "$out" ] && { echo "$out exists; delete it and the pg-data volume to regenerate"; exit 0; }
umask 077                                   # file readable by you only
while IFS='=' read -r name _; do
  [ -z "$name" ] && continue
  if [ "$name" = HOFAA_TINK_KEYSET ]; then    # an encryption keyset, not a password (Step 3.5)
    echo "$name=$(tinkey create-keyset --key-template AES256_GCM --out-format json 2>/dev/null | base64 | tr -d '\n')" >> "$out"
    continue
  fi
  echo "$name=$(openssl rand -base64 24 | tr -d '/+=' | cut -c1-24)" >> "$out"
done < infra/local/.env.example
echo "wrote $out"

#!/usr/bin/env bash
# Put a fresh access token for a test user into $TOKEN in the CURRENT terminal.
# Usage:  source scripts/token.sh [user]      (default: alice)
# The password is read from infra/local/.env and is never printed.

if [[ "${BASH_SOURCE[0]}" == "$0" ]]; then
  echo "Run it with 'source', otherwise \$TOKEN is lost when the script ends:" >&2
  echo "  source scripts/token.sh ${1:-alice}" >&2
  exit 1
fi

_hofaa_token() {
  local user="${1:-alice}"
  local root envfile issuer pw resp t
  root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
  envfile="$root/infra/local/.env"
  issuer="${KEYCLOAK_ISSUER_URI:-http://localhost:8180/realms/hofaabasics}"

  pw="$(grep '^LOAD_TEST_USER_PASSWORD=' "$envfile" 2>/dev/null | cut -d= -f2- | tr -d '\r\n')"
  if [[ -z "$pw" ]]; then
    echo "token.sh: LOAD_TEST_USER_PASSWORD not found in $envfile" >&2
    return 1
  fi

  resp="$(printf '%s' "$pw" | curl -sS -X POST "$issuer/protocol/openid-connect/token" \
            -d grant_type=password -d client_id=hofaa-web -d "username=$user" \
            --data-urlencode "password@-")"
  pw=""

  if [[ -z "$resp" ]]; then
    echo "token.sh: no answer from Keycloak at $issuer (is the container running?)" >&2
    return 1
  fi
  t="$(jq -r '.access_token // empty' <<<"$resp")"
  if [[ -z "$t" ]]; then
    echo "token.sh: no token for $user: $(jq -r '"\(.error): \(.error_description)"' <<<"$resp")" >&2
    return 1
  fi

  TOKEN="$t"
  echo "TOKEN set for $user (valid for $(jq -r .expires_in <<<"$resp") seconds)"
}

_hofaa_token "$@"
unset -f _hofaa_token
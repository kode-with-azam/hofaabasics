#!/usr/bin/env bash
# Runs once, on an empty data volume. One user and one database per Postgres-backed service;
# each module gets its own schema inside its service's database (Step 1.11).
set -euo pipefail

create_db() {          # $1 = database name, $2 = password (from .env)
  psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d postgres \
       -v db="$1" -v role="$1_svc" -v pw="$2" <<'SQL'
CREATE ROLE :"role" LOGIN PASSWORD :'pw';
CREATE DATABASE :"db" OWNER :"role";
REVOKE CONNECT ON DATABASE :"db" FROM PUBLIC;     -- nobody but the owner may connect
SQL
}

create_db storefront "$STOREFRONT_DB_PASSWORD"   # schemas pricing, users, catalog (Phase 7A)
psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d storefront -c 'CREATE EXTENSION IF NOT EXISTS vector'   # admin only; Phase 7A
create_db inventory "$INVENTORY_DB_PASSWORD"
create_db orders    "$ORDERS_DB_PASSWORD"       # schemas orders, support (Phase S4)
create_db payment   "$PAYMENT_DB_PASSWORD"
create_db shipping  "$SHIPPING_DB_PASSWORD"
create_db insights  "$INSIGHTS_DB_PASSWORD"     # Step 6.11; schemas audit, reporting
create_db tenants   "$TENANTS_DB_PASSWORD"     # Phase S1

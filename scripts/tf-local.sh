#!/usr/bin/env bash
# usage: scripts/tf-local.sh init | plan | apply | import ...   (Terraform in infra/terraform/local, secrets from .env)
set -euo pipefail                                   # stop at the first error, an unset variable, or a failed pipe
set -a; . infra/local/.env; set +a                  # load .env into this script's environment
export TF_VAR_keycloak_admin_password="$KEYCLOAK_ADMIN_PASSWORD"
export TF_VAR_kc_gateway_client_secret="$KC_GATEWAY_CLIENT_SECRET"
export TF_VAR_kc_load_test_client_secret="$KC_LOAD_TEST_CLIENT_SECRET"
export TF_VAR_load_test_user_password="$LOAD_TEST_USER_PASSWORD"
export TF_VAR_kc_insights_service_client_secret="$KC_INSIGHTS_SERVICE_CLIENT_SECRET"
exec terraform -chdir=infra/terraform/local "$@"    # "$@" passes on whatever you typed after the script name
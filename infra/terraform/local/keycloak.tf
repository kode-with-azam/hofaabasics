# Step 3.6: the hofaabasics realm as code. Terraform is the only way this realm changes.
# Secrets arrive as TF_VAR_* environment variables from scripts/tf-local.sh; no value is ever written here.

variable "keycloak_admin_password" {
  type      = string
  sensitive = true          # Terraform prints "(sensitive value)" instead of the value
}
variable "kc_gateway_client_secret" {
  type      = string
  sensitive = true
}
variable "kc_load_test_client_secret" {
  type      = string
  sensitive = true
}
variable "load_test_user_password" {
  type      = string
  sensitive = true
}
variable "kc_insights_service_client_secret" {
  type      = string
  sensitive = true
}
provider "keycloak" {
  url       = "http://localhost:8180"
  client_id = "admin-cli"
  username  = "admin"
  password  = var.keycloak_admin_password
  client_timeout = 60          # seconds; a busy local Keycloak can take a while to answer
}

resource "keycloak_realm" "hofaabasics" {
  realm                 = "hofaabasics"
  access_token_lifespan = "5m"
  password_policy       = "length(12) and notUsername"
  ssl_required          = "external"     # plain HTTP only from localhost; every other login must use HTTPS
}

resource "keycloak_role" "realm" {
  for_each = toset(["customer", "staff", "tenant-admin", "platform-root"])
  realm_id = keycloak_realm.hofaabasics.id
  name     = each.value
}

resource "keycloak_openid_client" "web" {
  realm_id                     = keycloak_realm.hofaabasics.id
  client_id                    = "hofaa-web"
  access_type                  = "PUBLIC"
  standard_flow_enabled        = true
  direct_access_grants_enabled = true      # the curl tests of Step 3.3 only; set to false before Phase 11
  pkce_code_challenge_method   = "S256"
  valid_redirect_uris          = ["http://localhost:4200/*"]
  web_origins                  = ["http://localhost:4200"]
}

resource "keycloak_openid_client" "gateway" {
  realm_id                 = keycloak_realm.hofaabasics.id
  client_id                = "hofaa-gateway"
  access_type              = "CONFIDENTIAL"
  client_secret            = var.kc_gateway_client_secret
  standard_flow_enabled    = false
  service_accounts_enabled = true          # it calls /internal/** (Step 10.5)
}

resource "keycloak_openid_client" "load_test" {
  realm_id                 = keycloak_realm.hofaabasics.id
  client_id                = "hofaa-load-test"
  access_type              = "CONFIDENTIAL"
  client_secret            = var.kc_load_test_client_secret
  standard_flow_enabled    = false
  service_accounts_enabled = true
}

resource "keycloak_openid_client_service_account_realm_role" "load_test_customer" {
  realm_id                = keycloak_realm.hofaabasics.id
  service_account_user_id = keycloak_openid_client.load_test.service_account_user_id
  role                    = keycloak_role.realm["customer"].name
}

locals {
  test_users = {
    alice = { first_name = "Alice", roles = ["customer"] }
    bob   = { first_name = "Bob",   roles = ["customer", "tenant-admin"] }
    ops   = { first_name = "Ops",   roles = ["platform-root"] }
  }
}

resource "keycloak_user" "test" {
  for_each       = local.test_users
  realm_id       = keycloak_realm.hofaabasics.id
  username       = each.key
  enabled        = true
  email          = "${each.key}@example.com"   # the user profile requires email, first and last name
  email_verified = true                         # otherwise the login fails: "Account is not fully set up"
  first_name     = each.value.first_name
  last_name      = "Tester"
  initial_password {
    value     = var.load_test_user_password
    temporary = false                           # true adds the required action UPDATE_PASSWORD
  }
}

resource "keycloak_user_roles" "test" {
  for_each   = local.test_users
  realm_id   = keycloak_realm.hofaabasics.id
  user_id    = keycloak_user.test[each.key].id
  role_ids   = [for r in each.value.roles : keycloak_role.realm[r].id]
  exhaustive = false        # add our roles; leave Keycloak's default roles (offline_access, ...) in place
}
# Step 6.11d: Keycloak keeps logins, failed logins and role changes for 30 days; insights-service imports them
resource "keycloak_realm_events" "audit" {
  realm_id                     = keycloak_realm.hofaabasics.id
  events_enabled               = true
  events_expiration            = 30 * 24 * 60 * 60          # seconds
  enabled_event_types          = ["LOGIN", "LOGIN_ERROR"]   # not every token refresh
  events_listeners             = ["jboss-logging"]
  admin_events_enabled         = true
  admin_events_details_enabled = true                       # role-mapping events then carry the role names
}

# insights-service's own identity: it may read events and nothing else
resource "keycloak_openid_client" "insights_service" {
  realm_id                 = keycloak_realm.hofaabasics.id
  client_id                = "hofaa-insights-service"
  access_type              = "CONFIDENTIAL"
  client_secret            = var.kc_insights_service_client_secret
  standard_flow_enabled    = false                          # no browser logins
  service_accounts_enabled = true                           # client-credentials tokens only
}

data "keycloak_openid_client" "realm_management" {
  realm_id  = keycloak_realm.hofaabasics.id
  client_id = "realm-management"                            # Keycloak's built-in client that holds the admin roles
}

resource "keycloak_openid_client_service_account_role" "insights_view_events" {
  realm_id                = keycloak_realm.hofaabasics.id
  service_account_user_id = keycloak_openid_client.insights_service.service_account_user_id
  client_id               = data.keycloak_openid_client.realm_management.id
  role                    = "view-events"                   # the smallest permission that works
}
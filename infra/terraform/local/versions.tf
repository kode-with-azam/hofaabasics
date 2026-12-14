terraform {
  required_version = ">= 1.10"
  required_providers {
    kafka = {
      source  = "Mongey/kafka"
      version = "~> 0.8"       # pin to the newest 0.x listed on registry.terraform.io
    }
    keycloak = {
      source  = "keycloak/keycloak"
      version = "~> 5.0"
    }
  }
}

provider "kafka" {
  bootstrap_servers = ["localhost:9092"]
  tls_enabled       = false    # the local broker only; shared environments use SASL and TLS
}
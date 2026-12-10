package com.hofaabasics.storefront.users.domain;

/** subject = Keycloak's permanent user ID (the token's "sub"), and the primary key of users.customer. */
public record Profile(String subject, String displayName, String email) {}
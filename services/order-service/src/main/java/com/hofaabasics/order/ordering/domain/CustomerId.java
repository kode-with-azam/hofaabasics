package com.hofaabasics.order.ordering.domain;

/** The Keycloak subject (`sub`) of the customer; always taken from the token, never from the request body. */
public record CustomerId(String value) {
    public CustomerId {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("customer id is required");
    }
}
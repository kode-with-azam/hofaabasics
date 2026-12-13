package com.hofaabasics.order.ordering.adapter.in.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import java.util.List;

/**
 * Deliberately has no customerId and no prices: the customer comes from the token, prices from the pricing service.
 * A client that sends "customerId" anyway is ignored (Jackson skips unknown fields), never trusted.
 */
record PlaceOrderRequest(@NotEmpty List<@Valid Line> lines) {
    record Line(@NotBlank String sku, @Positive int quantity) {}
}
package com.hofaabasics.order.ordering.domain.port.in;

import com.hofaabasics.order.ordering.domain.CustomerId;
import java.util.Map;

/** What the customer asked for: SKU to quantity. Prices are never taken from the client. */
public record PlaceOrderCommand(CustomerId customerId, Map<String, Integer> quantitiesBySku) {
    public PlaceOrderCommand { quantitiesBySku = Map.copyOf(quantitiesBySku); }
}
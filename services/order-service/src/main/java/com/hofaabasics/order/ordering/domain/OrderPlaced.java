package com.hofaabasics.order.ordering.domain;

import java.util.List;

import com.hofaabasics.platform.money.Money;

public record OrderPlaced(OrderId orderId, CustomerId customerId, Money total, List<OrderLine> lines) implements DomainEvent {
    public OrderPlaced { lines = List.copyOf(lines); }
}
package com.hofaabasics.order.ordering.domain;

import com.hofaabasics.platform.money.Money;

public record OrderPlaced(OrderId orderId, CustomerId customerId, Money total) implements DomainEvent {}
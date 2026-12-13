package com.hofaabasics.order.ordering.domain;

import com.hofaabasics.platform.money.Money;
import java.time.Instant;

/** One row of "my orders": everything the list shows, nothing that needs the lines. */
public record OrderSummary(OrderId id, OrderStatus status, Money total, Instant placedAt) {}
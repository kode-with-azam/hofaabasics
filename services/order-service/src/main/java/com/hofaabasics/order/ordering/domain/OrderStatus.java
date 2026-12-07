package com.hofaabasics.order.ordering.domain;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** Every arrow of the order state diagram (Step 1.3); any transition not listed here is refused. */
public enum OrderStatus {
    PENDING, ON_HOLD, CONFIRMED, PAYMENT_ACTION_REQUIRED, SHIPPED, SHIPPING_FAILED, DELIVERED, CANCELLED, REFUNDED;

    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED = new EnumMap<>(OrderStatus.class);
    static {
        ALLOWED.put(PENDING, EnumSet.of(CONFIRMED, CANCELLED, ON_HOLD));
        ALLOWED.put(ON_HOLD, EnumSet.of(PENDING, CANCELLED));
        ALLOWED.put(CONFIRMED, EnumSet.of(CANCELLED, PAYMENT_ACTION_REQUIRED, SHIPPED, SHIPPING_FAILED));
        ALLOWED.put(PAYMENT_ACTION_REQUIRED, EnumSet.of(CONFIRMED, CANCELLED));
        ALLOWED.put(SHIPPED, EnumSet.of(DELIVERED));
        ALLOWED.put(SHIPPING_FAILED, EnumSet.of(REFUNDED));
        ALLOWED.put(DELIVERED, EnumSet.noneOf(OrderStatus.class));
        ALLOWED.put(CANCELLED, EnumSet.noneOf(OrderStatus.class));
        ALLOWED.put(REFUNDED, EnumSet.noneOf(OrderStatus.class));
    }

    public boolean canMoveTo(OrderStatus next) { return ALLOWED.get(this).contains(next); }
}
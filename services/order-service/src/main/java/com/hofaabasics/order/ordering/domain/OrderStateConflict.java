package com.hofaabasics.order.ordering.domain;

import com.hofaabasics.platform.error.DomainException;
import com.hofaabasics.platform.error.ErrorKind;
import java.util.Map;

/** 409: the order's current status does not allow this change. */
public final class OrderStateConflict extends DomainException {
    public OrderStateConflict(OrderId id, OrderStatus from, OrderStatus to) {
        super("ORDER_STATE_CONFLICT", ErrorKind.CONFLICT, "Order cannot go from " + from + " to " + to,
                Map.of("orderId", id.value().toString(), "from", from.name(), "to", to.name()));
    }
}
package com.hofaabasics.order.ordering.domain.port.in;

import com.hofaabasics.order.ordering.domain.OrderId;

public interface PlaceOrderOnceUseCase {
    /** Places the order, or returns the order an earlier request with the same key placed. */
    Placed place(PlaceOrderCommand command, String idempotencyKey);

    record Placed(OrderId orderId, boolean replayed) {}
}
package com.hofaabasics.order.ordering.domain.port.in;

import com.hofaabasics.order.ordering.domain.CustomerId;
import com.hofaabasics.order.ordering.domain.Order;
import com.hofaabasics.order.ordering.domain.OrderId;

public interface GetMyOrderUseCase {
    /** The caller's own order. Throws OrderNotFound if it doesn't exist or isn't theirs. */
    Order get(CustomerId caller, OrderId id);
}
package com.hofaabasics.order.ordering.domain.port.in;

import com.hofaabasics.order.ordering.domain.OrderId;

public interface PlaceOrderUseCase {
    OrderId place(PlaceOrderCommand command);
}
package com.hofaabasics.order.ordering.application;

import com.hofaabasics.order.ordering.domain.CustomerId;
import com.hofaabasics.order.ordering.domain.Order;
import com.hofaabasics.order.ordering.domain.OrderId;
import com.hofaabasics.order.ordering.domain.OrderNotFound;
import com.hofaabasics.order.ordering.domain.port.in.GetMyOrderUseCase;
import com.hofaabasics.order.ordering.domain.port.out.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class GetMyOrderService implements GetMyOrderUseCase {

    private final OrderRepository orders;

    GetMyOrderService(OrderRepository orders) { this.orders = orders; }

    @Override
    @Transactional(readOnly = true)
    public Order get(CustomerId caller, OrderId id) {
        return orders.findById(id)
                .filter(order -> order.customerId().equals(caller))   // someone else's order looks exactly like a missing one
                .orElseThrow(OrderNotFound::new);
    }
}
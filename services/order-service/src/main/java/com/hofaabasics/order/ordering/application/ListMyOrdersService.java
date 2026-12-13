package com.hofaabasics.order.ordering.application;

import com.hofaabasics.order.ordering.domain.CustomerId;
import com.hofaabasics.order.ordering.domain.OrderSummaryPage;
import com.hofaabasics.order.ordering.domain.port.in.ListMyOrdersUseCase;
import com.hofaabasics.order.ordering.domain.port.out.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ListMyOrdersService implements ListMyOrdersUseCase {

    private final OrderRepository orders;

    ListMyOrdersService(OrderRepository orders) { this.orders = orders; }

    @Override
    @Transactional(readOnly = true)      // read-only: Hibernate skips dirty checking, and the database may optimise
    public OrderSummaryPage list(CustomerId customer, String cursor, int size) {
        return orders.findByCustomer(customer, cursor, size);
    }
}
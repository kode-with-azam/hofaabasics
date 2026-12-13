package com.hofaabasics.order.ordering.domain.port.out;

import com.hofaabasics.order.ordering.domain.CustomerId;
import com.hofaabasics.order.ordering.domain.Order;
import com.hofaabasics.order.ordering.domain.OrderId;
import com.hofaabasics.order.ordering.domain.OrderSummaryPage;

import java.util.Optional;

public interface OrderRepository {
    void save(Order order);
    Optional<Order> findById(OrderId id);
    /** One customer's orders, newest first. cursor = null for the first page. */
    OrderSummaryPage findByCustomer(CustomerId customer, String cursor, int size);
}
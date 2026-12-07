package com.hofaabasics.order.ordering.domain.port.out;

import com.hofaabasics.order.ordering.domain.Order;
import com.hofaabasics.order.ordering.domain.OrderId;
import java.util.Optional;

public interface OrderRepository {
    void save(Order order);
    Optional<Order> findById(OrderId id);
}
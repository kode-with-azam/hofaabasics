package com.hofaabasics.order.ordering.adapter.out.persistence;

import com.hofaabasics.order.ordering.domain.Order;
import com.hofaabasics.order.ordering.domain.OrderId;
import com.hofaabasics.order.ordering.domain.port.out.OrderRepository;
import com.hofaabasics.order.ordering.domain.CustomerId;
import com.hofaabasics.order.ordering.domain.OrderSummaryPage;
import com.hofaabasics.platform.web.Cursors;

import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Window;

@Component
@RequiredArgsConstructor
class OrderRepositoryAdapter implements OrderRepository {
    private final OrderJpaRepository jpa;
    private final OrderPersistenceMapper mapper;

    /** Insert a new order, or update the stored row; Hibernate checks and bumps the version. */
    @Override
    @Transactional
    public void save(Order order) {
        jpa.findById(order.id().value()).ifPresentOrElse(
                existing -> mapper.copyChangeableFields(order, existing),
                () -> jpa.save(mapper.newEntity(order)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Order> findById(OrderId id) {
        return jpa.findById(id.value()).map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderSummaryPage findByCustomer(CustomerId customer, String cursor, int size) {
        Window<OrderEntity> window = jpa.findByCustomerIdOrderByCreatedAtDescIdDesc(
                customer.value(), Cursors.decode(cursor), Limit.of(size));     // a bad cursor throws InvalidCursor -> 400
        var items = window.getContent().stream().map(mapper::toSummary).toList();
        String next = window.hasNext() && !items.isEmpty()
                ? Cursors.encode(window.positionAt(items.size() - 1))           // "after the last row of this page"
                : null;
        return new OrderSummaryPage(items, next);
    }
}
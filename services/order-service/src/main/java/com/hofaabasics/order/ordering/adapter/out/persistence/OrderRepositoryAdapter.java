package com.hofaabasics.order.ordering.adapter.out.persistence;

import com.hofaabasics.order.ordering.domain.Order;
import com.hofaabasics.order.ordering.domain.OrderId;
import com.hofaabasics.order.ordering.domain.port.out.OrderRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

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
}
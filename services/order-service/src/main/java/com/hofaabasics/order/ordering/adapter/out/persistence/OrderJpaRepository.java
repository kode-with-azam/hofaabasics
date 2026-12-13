package com.hofaabasics.order.ordering.adapter.out.persistence;

import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.ScrollPosition;
import org.springframework.data.domain.Window;
import org.springframework.data.jpa.repository.JpaRepository;

interface OrderJpaRepository extends JpaRepository<OrderEntity, UUID> {
    // Spring Data builds the keyset query from the method name:
    //   WHERE customer_id = ? AND (created_at, id) < (last seen)  ORDER BY created_at DESC, id DESC  LIMIT ?
    // The tenant filter (@TenantId) is added automatically, as on every query.
    Window<OrderEntity> findByCustomerIdOrderByCreatedAtDescIdDesc(String customerId, ScrollPosition position, Limit limit);
}
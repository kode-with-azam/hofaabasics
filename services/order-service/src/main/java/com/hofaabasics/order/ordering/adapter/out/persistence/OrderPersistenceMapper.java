package com.hofaabasics.order.ordering.adapter.out.persistence;

import com.hofaabasics.order.ordering.domain.*;
import com.hofaabasics.platform.money.Money;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class OrderPersistenceMapper {

    OrderEntity newEntity(Order order) {
        var entity = new OrderEntity();
        entity.setId(order.id().value());
        entity.setCustomerId(order.customerId().value());
        for (OrderLine line : order.lines()) {
            var row = new OrderLineEntity();
            row.setId(UUID.randomUUID());
            row.setOrder(entity);
            row.setSku(line.sku());
            row.setQuantity(line.quantity());
            row.setUnitCents(line.unitPrice().cents());
            entity.getLines().add(row);
        }
        copyChangeableFields(order, entity);
        return entity;
    }

    /** What can change after placing: status, cancel reason and the total. Lines never change. */
    void copyChangeableFields(Order order, OrderEntity entity) {
        entity.setStatus(order.status());
        entity.setCancelReason(order.cancelReason());
        entity.setTotalCents(order.total().cents());
    }

    Order toDomain(OrderEntity e) {
        var lines = e.getLines().stream()
                .map(l -> new OrderLine(l.getSku(), l.getQuantity(), Money.ofCents(l.getUnitCents())))
                .toList();
        return Order.restore(new OrderId(e.getId()), new CustomerId(e.getCustomerId()), lines, e.getStatus(), e.getCancelReason());
    }

    /** For lists: reads only the order row, never the lines (no N+1 queries). */
    OrderSummary toSummary(OrderEntity e) {
        return new OrderSummary(new OrderId(e.getId()), e.getStatus(), Money.ofCents(e.getTotalCents()), e.getCreatedAt());
    }
}
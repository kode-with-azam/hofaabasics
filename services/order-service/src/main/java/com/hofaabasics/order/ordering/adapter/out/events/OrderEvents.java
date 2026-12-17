package com.hofaabasics.order.ordering.adapter.out.events;

import com.hofaabasics.order.ordering.domain.DomainEvent;
import com.hofaabasics.order.ordering.domain.OrderPlaced;
import com.hofaabasics.platform.events.EventEnvelope;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Turns domain events into the published contract (contracts/events/order-service/). The domain never sees this shape. */
@Component
class OrderEvents {

    static final String TOPIC = "orders.events";

    EventEnvelope<?> toEnvelope(DomainEvent event) {
        return toEnvelope(event, UUID.randomUUID(), Instant.now());
    }

    /** Fixed ID and time, so the contract test can compare against the example file. */
    EventEnvelope<?> toEnvelope(DomainEvent event, UUID eventId, Instant occurredAt) {
        return switch (event) {
            case OrderPlaced placed -> new EventEnvelope<>(eventId, "OrderPlaced", 1, occurredAt,
                    placed.orderId().value().toString(), OrderPlacedV1.from(placed));
            default -> throw new IllegalArgumentException("No contract for " + event.getClass().getSimpleName());
        };
    }

    record OrderPlacedV1(String orderId, String customerId, String currency, long totalCents, List<Line> lines) {
        record Line(String sku, int quantity, long unitPriceCents) {}

        static OrderPlacedV1 from(OrderPlaced e) {
            var lines = e.lines().stream()
                    .map(l -> new Line(l.sku(), l.quantity(), l.unitPrice().cents()))
                    .toList();
            return new OrderPlacedV1(e.orderId().value().toString(), e.customerId().value(), "CAD", e.total().cents(), lines);
        }
    }
}
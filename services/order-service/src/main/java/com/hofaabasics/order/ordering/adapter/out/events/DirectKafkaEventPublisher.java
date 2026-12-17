package com.hofaabasics.order.ordering.adapter.out.events;

import com.hofaabasics.order.ordering.domain.DomainEvent;
import com.hofaabasics.order.ordering.domain.OrderPlaced;
import com.hofaabasics.order.ordering.domain.port.out.EventPublisher;
import java.time.Instant;
import java.util.UUID;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Step 6.1: the naive dual write that most codebases start with. DELIBERATELY BROKEN.
 * It sends to Kafka inside the order's database transaction, so:
 *  - Kafka down: send() blocks up to max.block.ms (60 s), then the order rolls back;
 *  - commit fails after the send: the event describes an order that never existed.
 * Step 6.4 replaces it with the transactional outbox.
 */
@Component
class DirectKafkaEventPublisher implements EventPublisher {

    static final String TOPIC = "orders.events";

    private final KafkaTemplate<String, String> kafka;
    private final JsonMapper json;

    DirectKafkaEventPublisher(KafkaTemplate<String, String> kafka, JsonMapper json) {
        this.kafka = kafka;
        this.json = json;
    }

    @Override
    public void publish(DomainEvent event) {
        if (!(event instanceof OrderPlaced placed)) {
            throw new IllegalArgumentException("No Kafka mapping for " + event.getClass().getSimpleName());
        }
        var message = new OrderPlacedMessage(UUID.randomUUID().toString(), "OrderPlaced", Instant.now(),
                placed.orderId().value().toString(), placed.customerId().value(), placed.total().cents());
        String key = message.orderId();                 // key = order ID: one order's events stay in order (Step 6.2)
        kafka.send(TOPIC, key, json.writeValueAsString(message));   // fire and forget: the classic mistake
    }

    record OrderPlacedMessage(String eventId, String type, Instant occurredAt,
                              String orderId, String customerId, long totalCents) {}
}
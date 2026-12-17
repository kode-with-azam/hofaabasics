package com.hofaabasics.order.ordering.adapter.out.events;

import com.hofaabasics.order.ordering.domain.DomainEvent;
import com.hofaabasics.order.ordering.domain.port.out.EventPublisher;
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

    private final KafkaTemplate<String, String> kafka;
    private final JsonMapper json;
    private final OrderEvents events;


    DirectKafkaEventPublisher(KafkaTemplate<String, String> kafka, JsonMapper json, OrderEvents events) {
        this.kafka = kafka;
        this.json = json;
        this.events = events;
    }

    @Override
    public void publish(DomainEvent event) {
        var envelope = events.toEnvelope(event);
        kafka.send(OrderEvents.TOPIC, envelope.aggregateId(), json.writeValueAsString(envelope));   // still the naive dual write
    }
    
}
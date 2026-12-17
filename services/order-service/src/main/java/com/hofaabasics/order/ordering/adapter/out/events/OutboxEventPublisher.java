package com.hofaabasics.order.ordering.adapter.out.events;

import com.hofaabasics.order.ordering.domain.DomainEvent;
import com.hofaabasics.order.ordering.domain.port.out.EventPublisher;
import org.slf4j.MDC;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** Step 6.4: an event is a row in the same transaction as the change. Kafka is the relay's job (Step 6.5). */
@Component
class OutboxEventPublisher implements EventPublisher {

    private final JdbcClient jdbc;
    private final JsonMapper json;
    private final OrderEvents events;

    OutboxEventPublisher(JdbcClient jdbc, JsonMapper json, OrderEvents events) {
        this.jdbc = jdbc;
        this.json = json;
        this.events = events;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)   // refuse to run outside the caller's transaction
    public void publish(DomainEvent event) {
        var envelope = events.toEnvelope(event);
        jdbc.sql("""
                INSERT INTO orders.outbox (id, aggregate_id, event_type, topic, payload, correlation_id)
                VALUES (:id, :aggregateId, :eventType, :topic, CAST(:payload AS jsonb), :correlationId)
                """)
            .param("id", envelope.eventId())
            .param("aggregateId", envelope.aggregateId())
            .param("eventType", envelope.eventType())
            .param("topic", OrderEvents.TOPIC)
            .param("payload", json.writeValueAsString(envelope))
            .param("correlationId", MDC.get("correlationId"))
            .update();
    }
}
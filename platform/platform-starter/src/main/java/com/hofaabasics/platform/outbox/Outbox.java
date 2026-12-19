package com.hofaabasics.platform.outbox;

import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** Step 6.4, shared: an event is a row in the caller's transaction. The relay sends it to Kafka. */
public class Outbox {

    private final JdbcClient jdbc;
    private final JsonMapper json;
    private final String table;

    public Outbox(JdbcClient jdbc, JsonMapper json, String table) {
        this.jdbc = jdbc;
        this.json = json;
        this.table = table;
    }

    @Transactional(propagation = Propagation.MANDATORY)   // refuse to run outside the caller's transaction
    public void add(UUID eventId, String topic, String key, String eventType, Object envelope) {
        jdbc.sql("INSERT INTO " + table + """
                 (id, aggregate_id, event_type, topic, payload, correlation_id)
                VALUES (:id, :key, :eventType, :topic, CAST(:payload AS jsonb), :correlationId)
                """)
            .param("id", eventId)
            .param("key", key)
            .param("eventType", eventType)
            .param("topic", topic)
            .param("payload", json.writeValueAsString(envelope))
            .param("correlationId", MDC.get("correlationId"))
            .update();
    }
}
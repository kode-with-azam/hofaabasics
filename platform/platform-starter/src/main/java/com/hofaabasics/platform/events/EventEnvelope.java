package com.hofaabasics.platform.events;

import java.time.Instant;
import java.util.UUID;

/** The one shape of every event on Kafka (Step 6.2). The payload is the event-specific part. */
public record EventEnvelope<T>(UUID eventId, String eventType, int version, Instant occurredAt,
                               String aggregateId, T payload) {

    public static <T> EventEnvelope<T> of(String eventType, int version, String aggregateId, T payload) {
        return new EventEnvelope<>(UUID.randomUUID(), eventType, version, Instant.now(), aggregateId, payload);
    }
}
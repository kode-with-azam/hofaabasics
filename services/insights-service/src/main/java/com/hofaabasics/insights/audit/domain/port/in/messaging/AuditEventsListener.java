package com.hofaabasics.insights.audit.adapter.in.messaging;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.hofaabasics.insights.audit.domain.AuditEntry;
import com.hofaabasics.insights.audit.domain.port.in.AppendAuditEntryUseCase;
import com.hofaabasics.platform.events.InvalidEventException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** Reads the audit.events contract (contracts/events/audit/) into this module's own records. */
@Component
class AuditEventsListener {

    private static final Logger log = LoggerFactory.getLogger(AuditEventsListener.class);

    private final JsonMapper json;
    private final AppendAuditEntryUseCase append;

    AuditEventsListener(JsonMapper json, AppendAuditEntryUseCase append) {
        this.json = json;
        this.append = append;
    }

    @KafkaListener(topics = "audit.events", groupId = "insights.audit")
    @Transactional
    void on(ConsumerRecord<String, String> record) {
        AuditEvent event = json.readValue(record.value(), AuditEvent.class);
        if (!"AuditRecorded".equals(event.eventType())) return;
        var header = record.headers().lastHeader("correlationId");
        if (header != null) MDC.put("correlationId", new String(header.value(), UTF_8));
        try {
            AuditEntry entry = toEntry(event);
            if (append.append(entry)) {
                log.info("Audit {} {}/{} by {} appended to {}'s chain", entry.action(), entry.resourceType(),
                        entry.resourceId(), entry.actorId(), entry.tenantId());
            } else {
                log.info("Duplicate audit entry {} ignored", entry.id());
            }
        } finally {
            MDC.remove("correlationId");
        }
    }

    private static AuditEntry toEntry(AuditEvent e) {
        var p = e.payload();
        if (e.eventId() == null || e.occurredAt() == null || p == null || blank(p.tenantId()) || blank(p.actorId())
                || blank(p.actorType()) || blank(p.action()) || blank(p.resourceType()) || blank(p.outcome())
                || blank(p.sourceService())) {
            throw new InvalidEventException("AuditRecorded needs eventId, occurredAt, tenantId, actor, action, resourceType, outcome and sourceService");
        }
        return new AuditEntry(e.eventId(), p.tenantId(),
                e.occurredAt().truncatedTo(ChronoUnit.MICROS),           // what Postgres keeps, so a recomputed hash matches
                p.actorId(), p.actorType(), p.action(), p.resourceType(), p.resourceId(), p.outcome(),
                p.sourceService(), p.correlationId(), p.details());
    }

    private static boolean blank(String s) { return s == null || s.isBlank(); }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record AuditEvent(UUID eventId, String eventType, int version, Instant occurredAt, Payload payload) {
        @JsonIgnoreProperties(ignoreUnknown = true)
        record Payload(String tenantId, String actorId, String actorType, String action, String resourceType,
                       String resourceId, String outcome, String sourceService, String correlationId,
                       Map<String, Object> details) {}
    }
}
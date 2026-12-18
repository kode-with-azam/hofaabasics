package com.hofaabasics.insights.audit.domain;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** One business action, as recorded. Immutable: entries are never changed once stored. */
public record AuditEntry(UUID id, String tenantId, Instant occurredAt, String actorId, String actorType,
                         String action, String resourceType, String resourceId, String outcome,
                         String sourceService, String correlationId, Map<String, Object> details) {}
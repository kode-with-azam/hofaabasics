package com.hofaabasics.platform.outbox;

import com.hofaabasics.platform.aop.AuditTrail;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/** Step 6.11c: every @AuditedAction becomes an AuditRecorded row in this service's outbox, in the same transaction. */
public class OutboxAuditTrail implements AuditTrail {

    public static final String TOPIC = "audit.events";
    private static final Set<String> STAFF_ROLES = Set.of("ROLE_staff", "ROLE_tenant-admin", "ROLE_platform-root");

    private final Outbox outbox;
    private final String sourceService;
    private final String tenantId;

    public OutboxAuditTrail(Outbox outbox, String sourceService, String tenantId) {
        this.outbox = outbox;
        this.sourceService = sourceService;
        this.tenantId = tenantId;            // one shop until Phase S1 puts the tenant on every request
    }

    @Override
    public void record(String action, String resourceType, String resourceId, String outcome) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean user = auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal());
        String actorId = !user ? "system"
                : auth instanceof JwtAuthenticationToken jwt ? jwt.getToken().getSubject()   // Keycloak's user ID, never changes
                : auth.getName();
        String actorType = !user ? "SYSTEM"
                : auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).anyMatch(STAFF_ROLES::contains)
                        ? "STAFF" : "USER";

        UUID eventId = UUID.randomUUID();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("tenantId", tenantId);
        payload.put("actorId", actorId);
        payload.put("actorType", actorType);
        payload.put("action", action);
        payload.put("resourceType", resourceType);
        payload.put("resourceId", resourceId);
        payload.put("outcome", outcome);
        payload.put("sourceService", sourceService);
        payload.put("correlationId", MDC.get("correlationId"));

        Map<String, Object> envelope = new LinkedHashMap<>();
        envelope.put("eventId", eventId);
        envelope.put("eventType", "AuditRecorded");
        envelope.put("version", 1);
        envelope.put("occurredAt", Instant.now().toString());
        envelope.put("aggregateId", resourceId);
        envelope.put("payload", payload);

        outbox.add(eventId, TOPIC, tenantId, "AuditRecorded", envelope);   // key = tenant: one shop's entries stay in order
    }
}
package com.hofaabasics.insights.audit.adapter.out.keycloak;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.hofaabasics.insights.audit.domain.AuditEntry;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import tools.jackson.databind.json.JsonMapper;

/** Keycloak's event JSON → audit entries. Keeps IDs, client and role names; never usernames, emails or IP addresses. */
class KeycloakEventMapper {

    private final JsonMapper json;
    private final String tenantId;

    KeycloakEventMapper(JsonMapper json, String tenantId) {
        this.json = json;
        this.tenantId = tenantId;
    }

    /** read = events in the page, whatever we kept; it tells the caller whether another page may follow. */
    record Page(int read, List<AuditEntry> entries) {}

    Page userEvents(String body) {
        UserEvent[] events = json.readValue(body, UserEvent[].class);
        List<AuditEntry> out = new ArrayList<>();
        for (UserEvent e : events) user(e).ifPresent(out::add);
        return new Page(events.length, out);
    }

    Page adminEvents(String body) {
        AdminEvent[] events = json.readValue(body, AdminEvent[].class);
        List<AuditEntry> out = new ArrayList<>();
        for (AdminEvent e : events) admin(e).ifPresent(out::add);
        return new Page(events.length, out);
    }

    private Optional<AuditEntry> user(UserEvent e) {
        boolean failed = "LOGIN_ERROR".equals(e.type());
        if (!failed && !"LOGIN".equals(e.type())) return Optional.empty();
        Map<String, Object> details = new TreeMap<>();
        if (e.clientId() != null) details.put("clientId", e.clientId());
        if (failed && e.error() != null) details.put("error", e.error());          // e.g. invalid_user_credentials
        return Optional.of(new AuditEntry(id(e.id(), "user", e.time(), e.type(), e.userId()), tenantId,
                Instant.ofEpochMilli(e.time()), e.userId() == null ? "unknown" : e.userId(),   // an unknown username has no id
                "USER", e.type(), "session", e.clientId(), failed ? "FAILED" : "SUCCESS", "keycloak", null, details));
    }

    private Optional<AuditEntry> admin(AdminEvent e) {
        if (!"REALM_ROLE_MAPPING".equals(e.resourceType()) || e.resourcePath() == null
                || !e.resourcePath().startsWith("users/")) return Optional.empty();
        String action = switch (String.valueOf(e.operationType())) {
            case "CREATE" -> "ROLE_GRANTED";
            case "DELETE" -> "ROLE_REMOVED";
            default -> null;
        };
        if (action == null) return Optional.empty();
        String user = e.resourcePath().split("/")[1];                                  // users/<id>/role-mappings/realm
        List<String> roles = e.representation() == null ? List.of()
                : Arrays.stream(json.readValue(e.representation(), Role[].class)).map(Role::name).sorted().toList();
        String actor = e.authDetails() == null || e.authDetails().userId() == null ? "unknown" : e.authDetails().userId();
        return Optional.of(new AuditEntry(id(e.id(), "admin", e.time(), action, user + roles), tenantId,
                Instant.ofEpochMilli(e.time()), actor, "STAFF", action, "user", user, "SUCCESS", "keycloak", null,
                Map.of("roles", roles)));
    }

    /** Keycloak's own event id when it has one; otherwise the same id from the same facts, so a re-read is still a duplicate. */
    static UUID id(String keycloakId, String kind, long time, String type, String subject) {
        if (keycloakId != null) {
            try {
                return UUID.fromString(keycloakId);
            } catch (IllegalArgumentException notAUuid) {
                // fall through to the derived id
            }
        }
        return UUID.nameUUIDFromBytes((kind + "|" + time + "|" + type + "|" + subject).getBytes(UTF_8));
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record UserEvent(String id, long time, String type, String clientId, String userId, String error) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record AdminEvent(String id, long time, AuthDetails authDetails, String operationType, String resourceType,
                      String resourcePath, String representation) {
        @JsonIgnoreProperties(ignoreUnknown = true)
        record AuthDetails(String userId) {}
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Role(String name) {}
}
package com.hofaabasics.insights.audit.adapter.out.persistence;

import com.hofaabasics.insights.audit.domain.AuditEntry;
import com.hofaabasics.insights.audit.domain.port.in.SearchAuditTrailUseCase.AuditItem;
import com.hofaabasics.insights.audit.domain.port.in.SearchAuditTrailUseCase.AuditQuery;
import com.hofaabasics.insights.audit.domain.port.out.AuditReader;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Component
class JdbcAuditReader implements AuditReader {

    private static final TypeReference<Map<String, Object>> MAP = new TypeReference<>() {};

    private final JdbcClient jdbc;
    private final JsonMapper json;

    JdbcAuditReader(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Override
    public List<AuditItem> find(AuditQuery q, Instant beforeAt, UUID beforeId, int limit) {
        StringBuilder sql = new StringBuilder("""
                SELECT id, tenant_id, occurred_at, actor_id, actor_type, action, resource_type, resource_id, outcome,
                       source_service, correlation_id, details::text AS details, chain_seq
                FROM audit.audit_entry
                WHERE tenant_id = :tenant""");
        Map<String, Object> params = new HashMap<>();
        params.put("tenant", q.tenantId());
        // only the filters that were given: SQL text is fixed words, values are always parameters
        add(sql, params, "resource_type = :resourceType", "resourceType", q.resourceType());
        add(sql, params, "resource_id = :resourceId", "resourceId", q.resourceId());
        add(sql, params, "actor_id = :actor", "actor", q.actorId());
        add(sql, params, "action = :action", "action", q.action());
        add(sql, params, "occurred_at >= :from", "from", utc(q.from()));
        add(sql, params, "occurred_at < :to", "to", utc(q.to()));
        if (beforeAt != null) {
            sql.append(" AND (occurred_at, id) < (:beforeAt, :beforeId)");      // keyset: strictly older than the cursor
            params.put("beforeAt", utc(beforeAt));
            params.put("beforeId", beforeId);
        }
        sql.append(" ORDER BY occurred_at DESC, id DESC LIMIT :limit");
        params.put("limit", limit);
        return jdbc.sql(sql.toString()).params(params).query(this::item).list();
    }

    private static void add(StringBuilder sql, Map<String, Object> params, String condition, String name, Object value) {
        if (value == null || (value instanceof String s && s.isBlank())) return;
        sql.append(" AND ").append(condition);
        params.put(name, value);
    }

    private static OffsetDateTime utc(Instant instant) {
        return instant == null ? null : OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    private AuditItem item(ResultSet rs, int row) throws SQLException {
        String details = rs.getString("details");
        var entry = new AuditEntry(rs.getObject("id", UUID.class), rs.getString("tenant_id"),
                rs.getObject("occurred_at", OffsetDateTime.class).toInstant(), rs.getString("actor_id"),
                rs.getString("actor_type"), rs.getString("action"), rs.getString("resource_type"),
                rs.getString("resource_id"), rs.getString("outcome"), rs.getString("source_service"),
                rs.getString("correlation_id"), details == null ? null : json.readValue(details, MAP));
        return new AuditItem(rs.getLong("chain_seq"), entry);
    }
}
package com.hofaabasics.insights.audit.adapter.out.persistence;

import com.hofaabasics.insights.audit.domain.AuditEntry;
import com.hofaabasics.insights.audit.domain.port.out.AuditLedger;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Component
@Transactional(propagation = Propagation.MANDATORY)
class JdbcAuditLedger implements AuditLedger {

    private static final TypeReference<Map<String, Object>> MAP = new TypeReference<>() {};

    private final JdbcClient jdbc;
    private final JsonMapper json;

    JdbcAuditLedger(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Override
    public void lockChain(String tenantId) {
        // an advisory lock on the shop's name: works before the shop has a chain_head row; released at commit
        jdbc.sql("SELECT 1 FROM (SELECT pg_advisory_xact_lock(hashtextextended(:t, 0))) l").param("t", tenantId)
                .query(Integer.class).single();
    }

    @Override
    public Optional<ChainHead> head(String tenantId) {
        return jdbc.sql("SELECT last_seq, last_hash FROM audit.chain_head WHERE tenant_id = :t").param("t", tenantId)
                .query((rs, n) -> new ChainHead(rs.getLong("last_seq"), rs.getString("last_hash")))
                .optional();
    }

    @Override
    public boolean insert(AuditEntry e, long seq, String prevHash, String hash) {
        return jdbc.sql("""
                INSERT INTO audit.audit_entry (id, tenant_id, occurred_at, actor_id, actor_type, action, resource_type,
                                               resource_id, outcome, source_service, correlation_id, details,
                                               chain_seq, prev_hash, hash)
                VALUES (:id, :tenant, :at, :actor, :actorType, :action, :resourceType,
                        :resourceId, :outcome, :source, :correlation, CAST(:details AS jsonb),
                        :seq, :prev, :hash)
                ON CONFLICT (id, occurred_at) DO NOTHING
                """)
                .param("id", e.id()).param("tenant", e.tenantId())
                .param("at", OffsetDateTime.ofInstant(e.occurredAt(), ZoneOffset.UTC))
                .param("actor", e.actorId()).param("actorType", e.actorType()).param("action", e.action())
                .param("resourceType", e.resourceType()).param("resourceId", e.resourceId())
                .param("outcome", e.outcome()).param("source", e.sourceService()).param("correlation", e.correlationId())
                .param("details", e.details() == null ? null : json.writeValueAsString(e.details()))
                .param("seq", seq).param("prev", prevHash).param("hash", hash)
                .update() == 1;
    }

    @Override
    public void advance(String tenantId, UUID lastId, long seq, String hash) {
        jdbc.sql("""
                INSERT INTO audit.chain_head (tenant_id, last_id, last_seq, last_hash) VALUES (:t, :id, :seq, :hash)
                ON CONFLICT (tenant_id) DO UPDATE
                  SET last_id = EXCLUDED.last_id, last_seq = EXCLUDED.last_seq, last_hash = EXCLUDED.last_hash, updated_at = now()
                """).param("t", tenantId).param("id", lastId).param("seq", seq).param("hash", hash).update();
    }

    @Override
    public List<StoredEntry> chain(String tenantId, long afterSeq) {
        return jdbc.sql("""
                SELECT id, tenant_id, occurred_at, actor_id, actor_type, action, resource_type, resource_id, outcome,
                       source_service, correlation_id, details::text AS details, chain_seq, prev_hash, hash
                FROM audit.audit_entry WHERE tenant_id = :t AND chain_seq > :after ORDER BY chain_seq
                """).param("t", tenantId).param("after", afterSeq).query(this::stored).list();
    }

    @Override
    public Optional<Checkpoint> checkpoint(String tenantId) {
        return jdbc.sql("SELECT verified_seq, verified_hash FROM audit.chain_checkpoint WHERE tenant_id = :t")
                .param("t", tenantId)
                .query((rs, n) -> new Checkpoint(rs.getLong("verified_seq"), rs.getString("verified_hash"))).optional();
    }

    @Override
    public void saveCheckpoint(String tenantId, long seq, String hash) {
        jdbc.sql("""
                INSERT INTO audit.chain_checkpoint (tenant_id, verified_seq, verified_hash) VALUES (:t, :seq, :hash)
                ON CONFLICT (tenant_id) DO UPDATE
                  SET verified_seq = EXCLUDED.verified_seq, verified_hash = EXCLUDED.verified_hash, verified_at = now()
                  WHERE audit.chain_checkpoint.verified_seq < EXCLUDED.verified_seq      -- never moves backwards
                """).param("t", tenantId).param("seq", seq).param("hash", hash).update();
    }

    private StoredEntry stored(ResultSet rs, int row) throws SQLException {
        String details = rs.getString("details");
        var entry = new AuditEntry(rs.getObject("id", UUID.class), rs.getString("tenant_id"),
                rs.getObject("occurred_at", OffsetDateTime.class).toInstant(), rs.getString("actor_id"),
                rs.getString("actor_type"), rs.getString("action"), rs.getString("resource_type"),
                rs.getString("resource_id"), rs.getString("outcome"), rs.getString("source_service"),
                rs.getString("correlation_id"), details == null ? null : json.readValue(details, MAP));
        return new StoredEntry(entry, rs.getLong("chain_seq"), rs.getString("prev_hash"), rs.getString("hash"));
    }
    
    @Override
    public List<String> tenants() {
        return jdbc.sql("SELECT tenant_id FROM audit.chain_head ORDER BY tenant_id").query(String.class).list();
    }
}
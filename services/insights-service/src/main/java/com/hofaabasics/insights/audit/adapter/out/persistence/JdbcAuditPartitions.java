package com.hofaabasics.insights.audit.adapter.out.persistence;

import com.hofaabasics.insights.audit.domain.port.out.AuditPartitions;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Monthly partitions of audit.audit_entry, named audit_entry_YYYY_MM as in V1. Names are built from YearMonth only. */
@Component
class JdbcAuditPartitions implements AuditPartitions {

    private static final DateTimeFormatter SUFFIX = DateTimeFormatter.ofPattern("yyyy_MM");
    private static final String PREFIX = "audit_entry_";

    private final JdbcClient jdbc;

    JdbcAuditPartitions(JdbcClient jdbc) { this.jdbc = jdbc; }

    @Override
    @Transactional(readOnly = true)
    public List<YearMonth> existing() {
        return jdbc.sql("""
                SELECT c.relname FROM pg_inherits i JOIN pg_class c ON c.oid = i.inhrelid
                WHERE i.inhparent = 'audit.audit_entry'::regclass
                """).query(String.class).list().stream()
                .filter(name -> name.matches(PREFIX + "\\d{4}_\\d{2}"))
                .map(name -> YearMonth.parse(name.substring(PREFIX.length()), SUFFIX))
                .toList();
    }

    @Override
    @Transactional
    public void create(YearMonth month) {
        jdbc.sql("CREATE TABLE IF NOT EXISTS audit.%s PARTITION OF audit.audit_entry FOR VALUES FROM ('%s') TO ('%s')"
                .formatted(name(month), month.atDay(1), month.plusMonths(1).atDay(1))).update();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean fullyVerified(YearMonth month) {
        return Boolean.TRUE.equals(jdbc.sql("""
                SELECT NOT EXISTS (
                  SELECT 1 FROM audit.%s e
                  LEFT JOIN audit.chain_checkpoint c ON c.tenant_id = e.tenant_id
                  WHERE c.verified_seq IS NULL OR e.chain_seq > c.verified_seq)
                """.formatted(name(month))).query(Boolean.class).single());
    }

    @Override
    @Transactional
    public void drop(YearMonth month) {
        jdbc.sql("DROP TABLE audit." + name(month)).update();        // whole months at once: instant, no bloat
    }

    private static String name(YearMonth month) { return PREFIX + month.format(SUFFIX); }
}
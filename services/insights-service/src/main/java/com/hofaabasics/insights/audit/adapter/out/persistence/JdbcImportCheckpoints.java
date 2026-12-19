package com.hofaabasics.insights.audit.adapter.out.persistence;

import com.hofaabasics.insights.audit.domain.port.out.ImportCheckpoints;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class JdbcImportCheckpoints implements ImportCheckpoints {

    private final JdbcClient jdbc;

    JdbcImportCheckpoints(JdbcClient jdbc) { this.jdbc = jdbc; }

    @Override
    @Transactional(readOnly = true)
    public Optional<Instant> readUntil(String source) {
        return jdbc.sql("SELECT read_until FROM audit.import_checkpoint WHERE source = :s").param("s", source)
                .query((rs, n) -> rs.getObject("read_until", OffsetDateTime.class).toInstant()).optional();
    }

    @Override
    @Transactional
    public void save(String source, Instant readUntil) {
        jdbc.sql("""
                INSERT INTO audit.import_checkpoint (source, read_until) VALUES (:s, :t)
                ON CONFLICT (source) DO UPDATE SET read_until = GREATEST(audit.import_checkpoint.read_until, EXCLUDED.read_until),
                                                   updated_at = now()
                """).param("s", source).param("t", OffsetDateTime.ofInstant(readUntil, ZoneOffset.UTC)).update();
    }
}
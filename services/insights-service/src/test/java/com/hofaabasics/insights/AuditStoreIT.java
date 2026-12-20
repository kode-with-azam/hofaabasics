package com.hofaabasics.insights;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest(properties = "INSIGHTS_DB_PASSWORD=not-used-in-tests")
@Import(TestcontainersConfiguration.class)
class AuditStoreIT {

    @Autowired JdbcClient jdbc;

    @Test
    void anEntryCanBeAddedButNeverChangedOrDeleted() {
        UUID id = UUID.randomUUID();
        jdbc.sql("""
                INSERT INTO audit.audit_entry (id, tenant_id, occurred_at, actor_id, actor_type, action, resource_type,
                               resource_id, outcome, source_service, chain_seq, hash)
                                VALUES (:id, 'hofaa', now(), 'test', 'SYSTEM', 'PRICE_CHANGED', 'price', 'LAP-001', 'SUCCESS', 'test', 1, :hash)
                """).param("id", id).param("hash", "0".repeat(64)).update();

        assertThatThrownBy(() -> jdbc.sql("UPDATE audit.audit_entry SET action = 'NOTHING' WHERE id = :id").param("id", id).update())
                .hasMessageContaining("append-only");
        assertThatThrownBy(() -> jdbc.sql("DELETE FROM audit.audit_entry WHERE id = :id").param("id", id).update())
                .hasMessageContaining("append-only");
        assertThat(jdbc.sql("SELECT action FROM audit.audit_entry WHERE id = :id").param("id", id).query(String.class).single())
                .isEqualTo("PRICE_CHANGED");
    }

    @Test
    void thisMonthAndTheNextThreeHavePartitions() {
        List<String> names = jdbc.sql("""
                SELECT c.relname FROM pg_inherits i JOIN pg_class c ON c.oid = i.inhrelid
                WHERE i.inhparent = 'audit.audit_entry'::regclass
                """).query(String.class).list();
        YearMonth now = YearMonth.now(ZoneOffset.UTC);
        for (int i = 0; i <= 3; i++) {
            assertThat(names).contains("audit_entry_" + now.plusMonths(i).format(DateTimeFormatter.ofPattern("yyyy_MM")));
        }
    }
}
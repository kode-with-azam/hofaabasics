package com.hofaabasics.insights;

import static org.assertj.core.api.Assertions.assertThat;

import com.hofaabasics.insights.audit.adapter.in.scheduling.AuditChainCheckJob;
import com.hofaabasics.insights.audit.domain.AuditEntry;
import com.hofaabasics.insights.audit.domain.port.in.AppendAuditEntryUseCase;
import com.hofaabasics.insights.audit.domain.port.in.VerifyAuditChainUseCase.ChainCheck;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest(properties = "INSIGHTS_DB_PASSWORD=not-used-in-tests")    // same properties as the other ITs: one shared context
@Import(TestcontainersConfiguration.class)
class AuditChainCheckIT {

    @Autowired AppendAuditEntryUseCase append;
    @Autowired AuditChainCheckJob job;
    @Autowired JdbcClient jdbc;
    @Autowired MeterRegistry meters;

    @Test
    void theNightlyCheckFindsTheTamperedShopAndOnlyThatOne() {
        String intact = shop(), tampered = shop();
        entry(intact, 0);
        entry(intact, 1);
        entry(tampered, 0);
        UUID edited = entry(tampered, 1);

        // someone with owner rights switches the trigger off and quietly edits an entry
        jdbc.sql("ALTER TABLE audit.audit_entry DISABLE TRIGGER trg_audit_entry_append_only").update();
        try {
            jdbc.sql("UPDATE audit.audit_entry SET actor_id = 'someone-else' WHERE id = :id").param("id", edited).update();
        } finally {
            jdbc.sql("ALTER TABLE audit.audit_entry ENABLE TRIGGER trg_audit_entry_append_only").update();
        }
        double before = meters.counter("audit.chain.broken").count();

        ChainCheck result = job.check();                                     // once only: lockAtLeastFor would skip a second call

        assertThat(result).isNotNull();
        assertThat(result.broken()).containsEntry(tampered, edited);
        assertThat(result.broken()).doesNotContainKey(intact);
        assertThat(meters.counter("audit.chain.broken").count() - before).isEqualTo(result.broken().size());
        assertThat(jdbc.sql("SELECT locked_by FROM audit.shedlock WHERE name = 'auditChainCheck'")
                .query(String.class).single()).startsWith("insights-service:");   // the platform's lock was taken
    }

    private static String shop() { return "shop-" + UUID.randomUUID().toString().substring(0, 8); }

    private UUID entry(String shop, int second) {
        UUID id = UUID.randomUUID();
        append.append(new AuditEntry(id, shop, Instant.now().truncatedTo(ChronoUnit.MICROS).minusSeconds(60 - second),
                "staff-1", "STAFF", "PRICE_CHANGED", "price", "LAP-001", "SUCCESS", "test", null, Map.of("toCents", 100)));
        return id;
    }
}
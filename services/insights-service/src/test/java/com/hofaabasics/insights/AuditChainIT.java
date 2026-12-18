package com.hofaabasics.insights;

import static org.assertj.core.api.Assertions.assertThat;

import com.hofaabasics.insights.audit.domain.port.in.VerifyAuditChainUseCase;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;

@SpringBootTest(properties = "INSIGHTS_DB_PASSWORD=not-used-in-tests")
@Import(TestcontainersConfiguration.class)
class AuditChainIT {

    @Autowired KafkaTemplate<String, String> kafka;
    @Autowired JdbcClient jdbc;
    @Autowired VerifyAuditChainUseCase verify;

    @Test
    void aRedeliveredEntryIsStoredOnce() throws Exception {
        String shop = shop();
        String entry = event(UUID.randomUUID(), shop, "PRICE_CHANGED");
        send(shop, entry);
        send(shop, entry);                                                   // the same event again
        UUID marker = UUID.randomUUID();
        send(shop, event(marker, shop, "STOCK_ADJUSTED"));                   // same key: read after both copies

        waitUntil(() -> stored(marker));
        assertThat(count(shop)).isEqualTo(2);
        assertThat(jdbc.sql("SELECT last_seq FROM audit.chain_head WHERE tenant_id = :t").param("t", shop)
                .query(Long.class).single()).isEqualTo(2);
    }

    @Test
    void eachEntryLinksToThePreviousOneAndAnEditIsDetected() throws Exception {
        String shop = shop();
        UUID first = UUID.randomUUID(), second = UUID.randomUUID(), third = UUID.randomUUID();
        send(shop, event(first, shop, "PRICE_CHANGED"));
        send(shop, event(second, shop, "PAYMENT_REFUNDED"));
        send(shop, event(third, shop, "PRODUCT_DELETED"));
        waitUntil(() -> stored(third));

        List<String> prevHashes = jdbc.sql("SELECT coalesce(prev_hash, '-') FROM audit.audit_entry WHERE tenant_id = :t ORDER BY chain_seq")
                .param("t", shop).query(String.class).list();
        List<String> hashes = jdbc.sql("SELECT hash FROM audit.audit_entry WHERE tenant_id = :t ORDER BY chain_seq")
                .param("t", shop).query(String.class).list();
        assertThat(prevHashes).containsExactly("-", hashes.get(0), hashes.get(1));   // each entry points at the one before
        assertThat(verify.firstBroken(shop)).isEmpty();

        // Someone with owner rights switches the trigger off and quietly edits the refund
        jdbc.sql("ALTER TABLE audit.audit_entry DISABLE TRIGGER trg_audit_entry_append_only").update();
        try {
            jdbc.sql("UPDATE audit.audit_entry SET resource_id = 'someone-else' WHERE id = :id").param("id", second).update();
        } finally {
            jdbc.sql("ALTER TABLE audit.audit_entry ENABLE TRIGGER trg_audit_entry_append_only").update();
        }

        assertThat(verify.firstBroken(shop)).contains(second);
    }

    @Test
    void twoShopsHaveSeparateChains() throws Exception {
        String bakery = shop(), bikes = shop();
        UUID b1 = UUID.randomUUID(), k1 = UUID.randomUUID();
        send(bakery, event(b1, bakery, "PRICE_CHANGED"));
        send(bikes, event(k1, bikes, "PRICE_CHANGED"));
        waitUntil(() -> stored(b1) && stored(k1));

        for (String shop : List.of(bakery, bikes)) {
            assertThat(jdbc.sql("SELECT chain_seq FROM audit.audit_entry WHERE tenant_id = :t").param("t", shop)
                    .query(Long.class).single()).isEqualTo(1);              // each shop starts its own chain at 1
            assertThat(verify.firstBroken(shop)).isEmpty();
        }
    }

    // --- helpers -------------------------------------------------------------------------------------------

    private static String shop() { return "shop-" + UUID.randomUUID().toString().substring(0, 8); }

    private static String event(UUID id, String shop, String action) {
        return """
            {"eventId":"%s","eventType":"AuditRecorded","version":1,"occurredAt":"%s","aggregateId":"LAP-001",
             "payload":{"tenantId":"%s","actorId":"staff-1","actorType":"STAFF","action":"%s","resourceType":"price",
                        "resourceId":"LAP-001","outcome":"SUCCESS","sourceService":"test","correlationId":"c-1",
                        "details":{"toCents":119900,"fromCents":129900}}}
            """.formatted(id, Instant.now(), shop, action);
    }

    private void send(String shop, String value) throws Exception {
        kafka.send("audit.events", shop, value).get();
    }

    private boolean stored(UUID id) {
        return jdbc.sql("SELECT count(*) FROM audit.audit_entry WHERE id = :id").param("id", id).query(Long.class).single() == 1;
    }

    private long count(String shop) {
        return jdbc.sql("SELECT count(*) FROM audit.audit_entry WHERE tenant_id = :t").param("t", shop).query(Long.class).single();
    }

    private static void waitUntil(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 90_000;
        while (!condition.getAsBoolean()) {
            if (System.currentTimeMillis() > deadline) throw new AssertionError("condition not met within 90 s");
            Thread.sleep(200);
        }
    }
}
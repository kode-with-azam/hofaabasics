package com.hofaabasics.inventory;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import com.hofaabasics.platform.events.DlqReplayEndpoint;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;

@SpringBootTest(properties = "INVENTORY_DB_PASSWORD=not-used-in-tests")
@Import(TestcontainersConfiguration.class)
class DlqReplayIT {

    @Autowired KafkaTemplate<String, String> kafka;
    @Autowired DlqReplayEndpoint replay;
    @Autowired JdbcClient jdbc;

    @Test
    void replaysOnlyThisGroupsRetryableLettersAndASecondReplayChangesNothing() throws Exception {
        String sku = "LAP-" + UUID.randomUUID().toString().substring(0, 8);
        stock(sku, 10);
        UUID parked = UUID.randomUUID();      // a good order parked while the database was down
        UUID poison = UUID.randomUUID();      // bad data: must stay in the DLQ
        UUID theirs = UUID.randomUUID();      // notification's letter: not inventory's to replay
        deadLetter(parked, orderPlaced(parked, sku), "inventory", "org.springframework.transaction.CannotCreateTransactionException");
        deadLetter(poison, "{not json", "inventory", "tools.jackson.core.exc.StreamReadException");
        deadLetter(theirs, orderPlaced(theirs, sku), "notification", "java.lang.IllegalStateException");

        Map<String, Object> result = replay.replay("orders.events", "inventory", null);

        assertThat((Integer) result.get("replayed")).isGreaterThanOrEqualTo(1);
        assertThat((Integer) result.get("skippedBadData")).isGreaterThanOrEqualTo(1);
        assertThat((Integer) result.get("otherGroups")).isGreaterThanOrEqualTo(1);
        waitUntil(() -> reservations(parked) == 1);

        replay.replay("orders.events", "inventory", null);          // the same letter again
        UUID marker = UUID.randomUUID();                             // same key as parked: read after the second copy
        kafka.send("orders.events", parked.toString(), orderPlaced(marker, sku)).get();
        waitUntil(() -> reservations(marker) == 1);

        assertThat(jdbc.sql("SELECT reserved FROM inventory.stock WHERE sku = :s").param("s", sku).query(Integer.class).single())
                .isEqualTo(2);                                       // parked + marker, not 3: the second replay was a duplicate
        assertThat(reservations(theirs)).isZero();
    }

    // --- helpers -------------------------------------------------------------------------------------------

    private void deadLetter(UUID key, String value, String group, String causeClass) throws Exception {
        var record = new ProducerRecord<String, String>("orders.events.dlq", key.toString(), value);
        record.headers().add(KafkaHeaders.DLT_ORIGINAL_TOPIC, "orders.events".getBytes(UTF_8));
        record.headers().add(KafkaHeaders.DLT_ORIGINAL_CONSUMER_GROUP, group.getBytes(UTF_8));
        record.headers().add(KafkaHeaders.DLT_EXCEPTION_CAUSE_FQCN, causeClass.getBytes(UTF_8));
        kafka.send(record).get();
    }

    private void stock(String sku, int available) {
        jdbc.sql("""
                INSERT INTO inventory.stock (id, tenant_id, sku, available, created_by, updated_by)
                VALUES (:id, 'hofaa', :sku, :available, 'test', 'test')
                """).param("id", UUID.randomUUID()).param("sku", sku).param("available", available).update();
    }

    private static String orderPlaced(UUID orderId, String sku) {
        return """
            {"eventId":"%s","eventType":"OrderPlaced","version":1,"aggregateId":"%s",
             "payload":{"orderId":"%s","lines":[{"sku":"%s","quantity":1}]}}
            """.formatted(UUID.nameUUIDFromBytes(orderId.toString().getBytes(UTF_8)), orderId, orderId, sku);
    }

    private long reservations(UUID orderId) {
        return jdbc.sql("SELECT count(*) FROM inventory.reservation WHERE order_id = :o").param("o", orderId).query(Long.class).single();
    }

    private static void waitUntil(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 90_000;
        while (!condition.getAsBoolean()) {
            if (System.currentTimeMillis() > deadline) throw new AssertionError("condition not met within 90 s");
            Thread.sleep(200);
        }
    }
}
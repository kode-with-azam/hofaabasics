package com.hofaabasics.inventory;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;

@SpringBootTest(properties = {"INVENTORY_DB_PASSWORD=not-used-in-tests", "hofaa.kafka.retry.initial-interval=100ms"})
@Import(TestcontainersConfiguration.class)
class PoisonMessageIT {

    @Autowired KafkaTemplate<String, String> kafka;
    @Autowired ConsumerFactory<String, String> consumerFactory;
    @Autowired JdbcClient jdbc;

    @Test
    void malformedJsonGoesToTheDlqAndTheNextEventStillGoesThrough() throws Exception {
        String sku = "LAP-" + UUID.randomUUID().toString().substring(0, 8);
        stock(sku, 10);
        UUID key = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        kafka.send("orders.events", key.toString(), "{not json").get();
        kafka.send("orders.events", key.toString(), orderPlaced(orderId, sku)).get();   // same key: queued right behind the poison

        ConsumerRecord<String, String> dead = dlqRecord(key);
        assertThat(dead.value()).isEqualTo("{not json");
        assertThat(header(dead, "kafka_dlt-original-topic")).isEqualTo("orders.events");
        assertThat(header(dead, "kafka_dlt-exception-cause-fqcn")).contains("jackson");   // fqcn is Spring's wrapper; the cause is the real one
        waitUntil(() -> reservations(orderId) == 1);                                     // the partition was not blocked
    }

    @Test
    void anInvalidEventGoesToTheDlqWithItsReason() throws Exception {
        UUID key = UUID.randomUUID();
        kafka.send("orders.events", key.toString(), """
            {"eventId":"%s","eventType":"OrderPlaced","version":1,"aggregateId":"%s",
             "payload":{"orderId":"not-a-uuid","lines":[{"sku":"LAP-001","quantity":1}]}}
            """.formatted(UUID.randomUUID(), key)).get();

        ConsumerRecord<String, String> dead = dlqRecord(key);
        assertThat(header(dead, "kafka_dlt-exception-cause-fqcn")).endsWith("InvalidEventException");
        assertThat(header(dead, "kafka_dlt-exception-stacktrace")).contains("not a UUID");
    }

    // --- helpers -------------------------------------------------------------------------------------------

    /** Reads orders.events.dlq with a throw-away group until the record with this key shows up. */
    private ConsumerRecord<String, String> dlqRecord(UUID key) {
        try (Consumer<String, String> consumer = consumerFactory.createConsumer("dlq-test-" + UUID.randomUUID(), null)) {
            consumer.subscribe(List.of("orders.events.dlq"));
            long deadline = System.currentTimeMillis() + 90_000;
            while (System.currentTimeMillis() < deadline) {
                for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofMillis(500))) {
                    if (key.toString().equals(record.key())) return record;
                }
            }
        }
        throw new AssertionError("no record with key " + key + " on orders.events.dlq within 90 s");
    }

    private static String header(ConsumerRecord<String, String> record, String name) {
        var header = record.headers().lastHeader(name);
        return header == null ? null : new String(header.value(), UTF_8);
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
            """.formatted(UUID.randomUUID(), orderId, orderId, sku);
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
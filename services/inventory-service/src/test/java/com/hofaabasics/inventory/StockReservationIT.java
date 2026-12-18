package com.hofaabasics.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;

@SpringBootTest(properties = "INVENTORY_DB_PASSWORD=not-used-in-tests")
@Import(TestcontainersConfiguration.class)
class StockReservationIT {

    @Autowired KafkaTemplate<String, String> kafka;
    @Autowired JdbcClient jdbc;

    @Test
    void aRedeliveredEventReservesOnlyOnce() throws Exception {
        String sku = "LAP-" + UUID.randomUUID().toString().substring(0, 8);
        stock(sku, 10);
        UUID orderId = UUID.randomUUID();
        String event = orderPlaced(UUID.randomUUID(), orderId, sku, 2);

        send(orderId, event);
        send(orderId, event);                                   // the same event again: what at-least-once can do
        UUID marker = UUID.randomUUID();
        send(orderId, orderPlaced(UUID.randomUUID(), marker, sku, 1));   // same key, so it is read after both copies

        waitUntil(() -> reservations(marker) == 1);             // the marker is done, so both copies were handled
        assertThat(level(sku)).containsEntry("available", 7).containsEntry("reserved", 3);   // 2 + 1, not 2 + 2 + 1
        assertThat(reservations(orderId)).isEqualTo(1);
    }

    @Test
    void notEnoughStockReservesNothing() throws Exception {
        String laptop = "LAP-" + UUID.randomUUID().toString().substring(0, 8);
        String mouse = "MOU-" + UUID.randomUUID().toString().substring(0, 8);
        stock(laptop, 5);
        stock(mouse, 1);
        UUID orderId = UUID.randomUUID();
        String event = """
            {"eventId":"%s","eventType":"OrderPlaced","version":1,"aggregateId":"%s",
             "payload":{"orderId":"%s","lines":[{"sku":"%s","quantity":1},{"sku":"%s","quantity":2}]}}
            """.formatted(UUID.randomUUID(), orderId, orderId, laptop, mouse);

        send(orderId, event);

        waitUntil(() -> reservations(orderId) == 2);
        assertThat(status(orderId)).containsOnly("REJECTED");
        assertThat(level(laptop)).containsEntry("available", 5).containsEntry("reserved", 0);   // the laptop was enough, but all or nothing
        assertThat(level(mouse)).containsEntry("available", 1).containsEntry("reserved", 0);
    }

    // --- helpers -------------------------------------------------------------------------------------------

    private void stock(String sku, int available) {
        jdbc.sql("""
                INSERT INTO inventory.stock (id, tenant_id, sku, available, created_by, updated_by)
                VALUES (:id, 'hofaa', :sku, :available, 'test', 'test')
                """).param("id", UUID.randomUUID()).param("sku", sku).param("available", available).update();
    }

    private static String orderPlaced(UUID eventId, UUID orderId, String sku, int quantity) {
        return """
            {"eventId":"%s","eventType":"OrderPlaced","version":1,"aggregateId":"%s","futureField":"ignored",
             "payload":{"orderId":"%s","currency":"CAD","lines":[{"sku":"%s","quantity":%d,"unitPriceCents":1000}]}}
            """.formatted(eventId, orderId, orderId, sku, quantity);
    }

    private void send(UUID key, String value) throws Exception {
        kafka.send("orders.events", key.toString(), value).get();
    }

    private Map<String, Object> level(String sku) {
        return jdbc.sql("SELECT available, reserved FROM inventory.stock WHERE sku = :sku").param("sku", sku).query().singleRow();
    }

    private long reservations(UUID orderId) {
        return jdbc.sql("SELECT count(*) FROM inventory.reservation WHERE order_id = :o").param("o", orderId).query(Long.class).single();
    }

    private java.util.List<String> status(UUID orderId) {
        return jdbc.sql("SELECT status FROM inventory.reservation WHERE order_id = :o").param("o", orderId).query(String.class).list();
    }

    private static void waitUntil(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 90_000;     // a fresh broker needs ~40 s before the group's first assignment
        while (!condition.getAsBoolean()) {
            if (System.currentTimeMillis() > deadline) throw new AssertionError("condition not met within 90 s");
            Thread.sleep(200);
        }
    }
}
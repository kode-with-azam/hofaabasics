package com.hofaabasics.inventory.stock.adapter.out.persistence;

import com.hofaabasics.inventory.stock.domain.port.out.StockLedger;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(propagation = Propagation.MANDATORY)
class JdbcStockLedger implements StockLedger {

    static final String TENANT = "hofaa";               // until Phase S1 brings the tenant in a Kafka header
    static final String ACTOR = "system:inventory";     // audit columns: who changed the row

    private final JdbcClient jdbc;

    JdbcStockLedger(JdbcClient jdbc) { this.jdbc = jdbc; }

    @Override
    public Map<String, Integer> lockAvailable(Set<String> skus) {
        Map<String, Integer> available = new HashMap<>();
        jdbc.sql("""
                SELECT sku, available FROM inventory.stock
                WHERE tenant_id = :tenant AND sku IN (:skus)
                ORDER BY sku
                FOR UPDATE
                """)
            .param("tenant", TENANT).param("skus", List.copyOf(skus))
            .query((rs, n) -> available.put(rs.getString("sku"), rs.getInt("available")))
            .list();
        return available;
    }

    @Override
    public void reserve(UUID orderId, Map<String, Integer> quantitiesBySku) {
        new TreeMap<>(quantitiesBySku).forEach((sku, quantity) -> {
            jdbc.sql("""
                    UPDATE inventory.stock
                    SET available = available - :q, reserved = reserved + :q, version = version + 1,
                        updated_at = now(), updated_by = :actor
                    WHERE tenant_id = :tenant AND sku = :sku
                    """)
                .param("q", quantity).param("actor", ACTOR).param("tenant", TENANT).param("sku", sku)
                .update();
            insertReservation(orderId, sku, quantity, "RESERVED");
        });
    }

    @Override
    public void recordRejected(UUID orderId, Map<String, Integer> quantitiesBySku) {
        new TreeMap<>(quantitiesBySku).forEach((sku, quantity) -> insertReservation(orderId, sku, quantity, "REJECTED"));
    }

    private void insertReservation(UUID orderId, String sku, int quantity, String status) {
        jdbc.sql("""
                INSERT INTO inventory.reservation (order_id, sku, tenant_id, quantity, status, created_by, updated_by)
                VALUES (:order, :sku, :tenant, :q, :status, :actor, :actor)
                """)
            .param("order", orderId).param("sku", sku).param("tenant", TENANT).param("q", quantity)
            .param("status", status).param("actor", ACTOR)
            .update();
    }
}
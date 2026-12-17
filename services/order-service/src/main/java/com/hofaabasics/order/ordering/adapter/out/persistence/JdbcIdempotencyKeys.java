package com.hofaabasics.order.ordering.adapter.out.persistence;

import com.hofaabasics.order.ordering.domain.CustomerId;
import com.hofaabasics.order.ordering.domain.OrderId;
import com.hofaabasics.order.ordering.domain.port.out.IdempotencyKeys;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(propagation = Propagation.MANDATORY)   // only ever inside the order's transaction
class JdbcIdempotencyKeys implements IdempotencyKeys {

    private final JdbcClient jdbc;

    JdbcIdempotencyKeys(JdbcClient jdbc) { this.jdbc = jdbc; }

    @Override
    public Optional<Previous> claim(CustomerId customer, String key, String requestHash) {
        int inserted = jdbc.sql("""
                INSERT INTO orders.idempotency_key (customer_id, idem_key, request_hash, expires_at)
                VALUES (:customer, :key, :hash, now() + interval '24 hours')
                ON CONFLICT (customer_id, idem_key) DO NOTHING
                """)
            .param("customer", customer.value()).param("key", key).param("hash", requestHash)
            .update();
        if (inserted == 1) return Optional.empty();                      // new key: this request goes ahead
        return Optional.of(jdbc.sql("""
                SELECT request_hash, order_id FROM orders.idempotency_key
                WHERE customer_id = :customer AND idem_key = :key
                """)
            .param("customer", customer.value()).param("key", key)
            .query((rs, n) -> new Previous(rs.getString("request_hash"),
                                           new OrderId(rs.getObject("order_id", UUID.class))))
            .single());
    }

    @Override
    public void complete(CustomerId customer, String key, OrderId result) {
        jdbc.sql("UPDATE orders.idempotency_key SET order_id = :order WHERE customer_id = :customer AND idem_key = :key")
            .param("order", result.value()).param("customer", customer.value()).param("key", key)
            .update();
    }
}
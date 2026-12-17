package com.hofaabasics.order.ordering.adapter.out.events;

import static org.assertj.core.api.Assertions.assertThat;

import com.hofaabasics.order.TestcontainersConfiguration;
import com.hofaabasics.order.ordering.domain.CustomerId;
import com.hofaabasics.order.ordering.domain.OrderId;
import com.hofaabasics.order.ordering.domain.port.in.PlaceOrderCommand;
import com.hofaabasics.order.ordering.domain.port.in.PlaceOrderUseCase;
import com.hofaabasics.order.ordering.domain.port.out.OrderRepository;
import com.hofaabasics.order.ordering.domain.port.out.PriceLookup;
import com.hofaabasics.platform.money.Money;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.kafka.KafkaContainer;

@SpringBootTest(properties = "ORDERS_DB_PASSWORD=not-used-in-tests")
@Import({TestcontainersConfiguration.class, DualWriteIT.FixedPrices.class})
class DualWriteIT {

    @TestConfiguration
    static class FixedPrices {
        @Bean @Primary
        PriceLookup fixedPrices() {               // no storefront needed: every SKU costs $10.00
            return skus -> skus.stream().collect(Collectors.toMap(sku -> sku, sku -> Money.ofCents(1000)));
        }
    }

    @Autowired PlaceOrderUseCase placeOrder;
    @Autowired OrderRepository orders;
    @Autowired PlatformTransactionManager transactions;
    @Autowired KafkaContainer kafka;
    @Autowired JdbcClient jdbc;

    /** Reads the topic from the beginning for up to 10 s, looking for a record with this key. */
    private boolean eventArrives(String topic, String key) {
        Map<String, Object> props = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "dual-write-it-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        try (var consumer = new KafkaConsumer<String, String>(props)) {
            consumer.subscribe(List.of(topic));
            long deadline = System.currentTimeMillis() + 10_000;
            while (System.currentTimeMillis() < deadline) {
                for (var record : consumer.poll(Duration.ofMillis(500))) {
                    if (key.equals(record.key())) return true;
                }
            }
            return false;
        }
    }

    @Test
    void aRolledBackOrderLeavesNoTrace() {
        OrderId id = new TransactionTemplate(transactions).execute(status -> {
            OrderId placed = placeOrder.place(new PlaceOrderCommand(
                    new CustomerId("alice-" + UUID.randomUUID()), Map.of("LAP-001", 1)));
            status.setRollbackOnly();             // the commit fails: a constraint, a lost connection, a crash
            return placed;
        });

        assertThat(orders.findById(id)).isEmpty();                                     // no order...
        assertThat(outboxRowsFor(id)).isZero();                                        // ...no event row...
        assertThat(eventArrives("orders.events", id.value().toString())).isFalse();   // ...and nothing on Kafka
    }

    @Test
    void aCommittedOrderLeavesExactlyOneUnpublishedEvent() {
        OrderId id = placeOrder.place(new PlaceOrderCommand(
                new CustomerId("alice-" + UUID.randomUUID()), Map.of("LAP-001", 2)));

        assertThat(orders.findById(id)).isPresent();
        Map<String, Object> row = jdbc.sql("""
                SELECT event_type, topic, published_at, payload->'payload'->>'totalCents' AS total
                FROM orders.outbox WHERE aggregate_id = :id
                """).param("id", id.value().toString()).query().singleRow();
        assertThat(row.get("event_type")).isEqualTo("OrderPlaced");
        assertThat(row.get("topic")).isEqualTo("orders.events");
        assertThat(row.get("published_at")).isNull();                                 // waiting for the relay (Step 6.5)
        assertThat(row.get("total")).isEqualTo("2000");                               // 2 x $10.00 from FixedPrices
    }

    private long outboxRowsFor(OrderId id) {
        return jdbc.sql("SELECT count(*) FROM orders.outbox WHERE aggregate_id = :id")
                .param("id", id.value().toString()).query(Long.class).single();
    }
}
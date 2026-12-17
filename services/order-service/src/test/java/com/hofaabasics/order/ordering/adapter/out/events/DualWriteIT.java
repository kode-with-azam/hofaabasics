package com.hofaabasics.order.ordering.adapter.out.events;

import static org.assertj.core.api.Assertions.assertThat;
import static java.nio.charset.StandardCharsets.UTF_8;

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
import java.util.Optional;
import java.util.stream.Collectors;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.MDC;
import tools.jackson.databind.json.JsonMapper;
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

@SpringBootTest(properties = {"ORDERS_DB_PASSWORD=not-used-in-tests", "hofaa.outbox.relay.enabled=true"})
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
    private Optional<ConsumerRecord<String, String>> recordFor(String topic, String key) {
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
                    if (key.equals(record.key())) return Optional.of(record);
                }
            }
            return Optional.empty();
        }
    }

    private boolean eventArrives(String topic, String key) {
        return recordFor(topic, key).isPresent();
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

    @Autowired JsonMapper json;

    @Test
    void aCommittedOrderIsPublishedByTheRelay() {
        String correlationId = "it-" + UUID.randomUUID();
        MDC.put("correlationId", correlationId);                  // what CorrelationIdFilter does for a real request
        OrderId id;
        try {
            id = placeOrder.place(new PlaceOrderCommand(
                    new CustomerId("alice-" + UUID.randomUUID()), Map.of("LAP-001", 2)));
        } finally {
            MDC.remove("correlationId");
        }

        var record = recordFor("orders.events", id.value().toString());
        assertThat(record).as("the relay sent the event to Kafka").isPresent();
        assertThat(new String(record.get().headers().lastHeader("correlationId").value(), UTF_8)).isEqualTo(correlationId);
        var envelope = json.readTree(record.get().value());
        assertThat(envelope.path("eventType").asString()).isEqualTo("OrderPlaced");
        assertThat(envelope.path("payload").path("totalCents").asLong()).isEqualTo(2000);

        assertThat(outboxRowsFor(id)).isEqualTo(1);                // exactly one event per order
        assertThat(eventuallyPublished(id)).isTrue();              // and the relay marked it
    }

    /** The row is marked in the relay's transaction right after Kafka's ack; give it a moment. */
    private boolean eventuallyPublished(OrderId id) {
        long deadline = System.currentTimeMillis() + 5_000;
        while (System.currentTimeMillis() < deadline) {
            long published = jdbc.sql("SELECT count(*) FROM orders.outbox WHERE aggregate_id = :id AND published_at IS NOT NULL")
                    .param("id", id.value().toString()).query(Long.class).single();
            if (published == 1) return true;
            try { Thread.sleep(200); } catch (InterruptedException e) { Thread.currentThread().interrupt(); return false; }
        }
        return false;
    }

    private long outboxRowsFor(OrderId id) {
        return jdbc.sql("SELECT count(*) FROM orders.outbox WHERE aggregate_id = :id")
                .param("id", id.value().toString()).query(Long.class).single();
    }
}
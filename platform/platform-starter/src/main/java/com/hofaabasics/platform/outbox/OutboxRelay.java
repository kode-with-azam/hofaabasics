package com.hofaabasics.platform.outbox;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.support.TransactionTemplate;

/** Step 6.5, shared: sends committed outbox rows to Kafka. At-least-once: a crash between ack and UPDATE re-sends a row. */
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private final JdbcClient jdbc;
    private final KafkaTemplate<String, String> kafka;
    private final TransactionTemplate transaction;
    private final String table;
    private final int batchSize;

    public OutboxRelay(JdbcClient jdbc, KafkaTemplate<String, String> kafka, TransactionTemplate transaction,
                       String table, int batchSize) {
        this.jdbc = jdbc;
        this.kafka = kafka;
        this.transaction = transaction;
        this.table = table;
        this.batchSize = batchSize;
    }

    @Scheduled(fixedDelayString = "${hofaa.outbox.relay.interval:500ms}")
    @SchedulerLock(name = "outboxRelay", lockAtMostFor = "PT5M")     // one relay at a time keeps each key's events in order
    public Integer relay() {
        int total = 0;
        Integer sent;
        do {
            sent = transaction.execute(status -> publishBatch());
            total += sent == null ? 0 : sent;
        } while (sent != null && sent == batchSize);                  // a full batch means a backlog: keep draining
        if (total > 0) log.info("Outbox relay sent {} event(s) from {}", total, table);
        return total;
    }

    private int publishBatch() {
        List<OutboxRow> rows = jdbc.sql("""
                SELECT id, aggregate_id, topic, payload::text AS payload, correlation_id
                FROM %s
                WHERE published_at IS NULL
                ORDER BY created_at
                LIMIT :limit
                FOR UPDATE SKIP LOCKED
                """.formatted(table)).param("limit", batchSize).query(OutboxRow.class).list();

        int sent = 0;
        for (OutboxRow row : rows) {
            try {
                var record = new ProducerRecord<>(row.topic(), row.aggregateId(), row.payload());
                if (row.correlationId() != null) {
                    record.headers().add("correlationId", row.correlationId().getBytes(UTF_8));
                }
                kafka.send(record).get(15, TimeUnit.SECONDS);          // wait for the broker's ack before marking
                jdbc.sql("UPDATE " + table + " SET published_at = now(), attempts = attempts + 1 WHERE id = :id")
                    .param("id", row.id()).update();
                sent++;
            } catch (Exception e) {
                if (e instanceof InterruptedException) Thread.currentThread().interrupt();
                String error = String.valueOf(e.getMessage());
                jdbc.sql("UPDATE " + table + " SET attempts = attempts + 1, last_error = :error WHERE id = :id")
                    .param("error", error.substring(0, Math.min(500, error.length())))
                    .param("id", row.id()).update();
                log.warn("Outbox relay: {} for key {} not sent, will retry: {}", row.id(), row.aggregateId(), error);
                break;                                                  // keep order: nothing after a failed event goes first
            }
        }
        return sent;
    }

    record OutboxRow(UUID id, String aggregateId, String topic, String payload, String correlationId) {}
}
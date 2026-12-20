package com.hofaabasics.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.hofaabasics.platform.retention.RetentionJob;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest(properties = "ORDERS_DB_PASSWORD=not-used-in-tests")
@Import(TestcontainersConfiguration.class)
class RetentionIT {

    @Autowired RetentionJob retention;
    @Autowired JdbcClient jdbc;

    @Test
    void sentOutboxRowsOlderThanSevenDaysGoAndEverythingElseStays() {
        UUID oldSent = row(Duration.ofDays(8), true);
        UUID recentSent = row(Duration.ofDays(1), true);
        UUID oldUnsent = row(Duration.ofDays(8), false);              // never sent: must survive, however old

        retention.run();                                             // once: the nightly schedule does the same

        assertThat(exists(oldSent)).isFalse();
        assertThat(exists(recentSent)).isTrue();
        assertThat(exists(oldUnsent)).isTrue();
    }

    private UUID row(Duration age, boolean sent) {
        UUID id = UUID.randomUUID();
        OffsetDateTime then = OffsetDateTime.now(ZoneOffset.UTC).minus(age);
        jdbc.sql("""
                INSERT INTO orders.outbox (id, aggregate_id, event_type, topic, payload, created_at, published_at)
                VALUES (:id, 'retention-test', 'RetentionTest', 'retention.test', '{}'::jsonb, :created, :published)
                """)
            .param("id", id).param("created", then).param("published", sent ? then : null)
            .update();
        return id;
    }

    private boolean exists(UUID id) {
        return jdbc.sql("SELECT count(*) FROM orders.outbox WHERE id = :id").param("id", id).query(Long.class).single() == 1;
    }
}
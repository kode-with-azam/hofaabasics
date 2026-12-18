package com.hofaabasics.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.hofaabasics.order.ordering.adapter.out.persistence.IdempotencyKeyCleanupJob;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import net.javacrumbs.shedlock.core.DefaultLockingTaskExecutor;
import net.javacrumbs.shedlock.core.LockConfiguration;
import net.javacrumbs.shedlock.core.LockProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest(properties = "ORDERS_DB_PASSWORD=not-used-in-tests")
@Import(TestcontainersConfiguration.class)
class SchedulingIT {

    @Autowired LockProvider lockProvider;
    @Autowired IdempotencyKeyCleanupJob cleanup;
    @Autowired JdbcClient jdbc;

    @Test
    void twoInstancesStartingTheSameJobAtOnceRunItOnce() {
        var executor = new DefaultLockingTaskExecutor(lockProvider);
        var runs = new AtomicInteger();
        String job = "test-" + UUID.randomUUID();
        Runnable tick = () -> executor.executeWithLock((Runnable) () -> {
                    runs.incrementAndGet();
                    pause(Duration.ofSeconds(2));                       // still running when the other tick arrives
                }, new LockConfiguration(Instant.now(), job, Duration.ofSeconds(30), Duration.ZERO));

        try (var instances = Executors.newVirtualThreadPerTaskExecutor()) {
            instances.submit(tick);
            instances.submit(tick);
        }                                                                // close() waits for both

        assertThat(runs).hasValue(1);
        assertThat(jdbc.sql("SELECT count(*) FROM orders.shedlock WHERE name = :n").param("n", job).query(Long.class).single())
                .isEqualTo(1);
    }

    @Test
    void cleanupDeletesOnlyExpiredKeys() {
        UUID customer = UUID.randomUUID();
        key(customer, "expired-key-0001", "now() - interval '1 hour'");
        key(customer, "fresh-key-000001", "now() + interval '23 hours'");

        cleanup.deleteExpired();

        assertThat(jdbc.sql("SELECT idem_key FROM orders.idempotency_key WHERE customer_id = :c")
        .param("c", customer.toString()).query(String.class).list())
        .containsExactly("fresh-key-000001");
    }

    private void key(UUID customer, String key, String expiresAt) {
        jdbc.sql("INSERT INTO orders.idempotency_key (customer_id, idem_key, request_hash, expires_at) VALUES (:c, :k, :h, "
                        + expiresAt + ")")
                        .param("c", customer.toString()).param("k", key).param("h", "0".repeat(64)).update();
    }

    private static void pause(Duration duration) {
        try {
            Thread.sleep(duration);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
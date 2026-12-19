package com.hofaabasics.order.ordering.adapter.out.persistence;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/** Step 6.10: deletes Idempotency-Keys past their 24 hours, in small batches so the table is never locked for long. */
@Component
public class IdempotencyKeyCleanupJob {

    private static final Logger log = LoggerFactory.getLogger(IdempotencyKeyCleanupJob.class);
    private static final int BATCH = 1_000;

    private final JdbcClient jdbc;
    private final TransactionTemplate transaction;

    IdempotencyKeyCleanupJob(JdbcClient jdbc, TransactionTemplate transaction) {
        this.jdbc = jdbc;
        this.transaction = transaction;
    }

    @Scheduled(cron = "${hofaa.idempotency.cleanup-cron:0 17 * * * *}", zone = "UTC")     // hourly at :17, away from the top of the hour
    @SchedulerLock(name = "idempotencyKeyCleanup", lockAtMostFor = "PT10M", lockAtLeastFor = "PT1M")
    public Integer deleteExpired() {
        int total = 0;
        int deleted;
        do {
            deleted = transaction.execute(status -> jdbc.sql("""
                    DELETE FROM orders.idempotency_key
                    WHERE ctid IN (SELECT ctid FROM orders.idempotency_key WHERE expires_at < now() LIMIT :batch)
                    """).param("batch", BATCH).update());
            total += deleted;
        } while (deleted == BATCH);                                          // a full batch: there may be more
        if (total > 0) log.info("Deleted {} expired idempotency key(s)", total);
        return total;
    }
}
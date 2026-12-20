package com.hofaabasics.platform.retention;

import com.hofaabasics.platform.retention.RetentionProperties.Rule;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.time.Instant;
import java.util.regex.Pattern;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.support.TransactionTemplate;

/** Step 6.13: one nightly job runs every retention rule of this service, in small batches, within a time budget. */
public class RetentionJob {

    private static final Logger log = LoggerFactory.getLogger(RetentionJob.class);
    private static final Pattern TABLE = Pattern.compile("[a-z][a-z0-9_]*\\.[a-z][a-z0-9_]*");   // schema.table, nothing else

    private final JdbcClient jdbc;
    private final TransactionTemplate transaction;
    private final RetentionProperties props;
    private final ObjectProvider<MeterRegistry> meters;

    public RetentionJob(JdbcClient jdbc, TransactionTemplate transaction, RetentionProperties props,
                        ObjectProvider<MeterRegistry> meters) {
        props.rules().forEach(RetentionJob::check);      // a bad rule stops the service at startup, not at 03:15
        this.jdbc = jdbc;
        this.transaction = transaction;
        this.props = props;
        this.meters = meters;
    }

    @Scheduled(cron = "${hofaa.retention.cron:0 15 3 * * *}", zone = "UTC")
    @SchedulerLock(name = "retention", lockAtMostFor = "PT30M")       // longer than any time budget
    public Long run() {
        Instant deadline = Instant.now().plus(props.timeBudget());
        long total = 0;
        for (Rule rule : props.rules()) {
            long deleted = purge(rule, deadline);
            total += deleted;
            log.info("Retention {}: {} row(s) deleted from {}", rule.name(), deleted, rule.table());
            if (!Instant.now().isBefore(deadline)) {
                log.warn("Retention stopped at its time budget of {}; the rest continues tomorrow", props.timeBudget());
                break;
            }
        }
        return total;
    }

    private long purge(Rule rule, Instant deadline) {
        // one batch: rows picked by their physical address, skipping rows another transaction holds
        String sql = "DELETE FROM %1$s WHERE ctid IN (SELECT ctid FROM %1$s WHERE %2$s LIMIT %3$d FOR UPDATE SKIP LOCKED)"
                .formatted(rule.table(), rule.where(), props.batchSize());
        long total = 0;
        while (Instant.now().isBefore(deadline)) {
            Integer deleted = transaction.execute(status -> jdbc.sql(sql).update());   // its own short transaction
            int batch = deleted == null ? 0 : deleted;
            total += batch;
            count(rule, batch);
            if (batch < props.batchSize()) break;                                         // nothing more to do
            pause(props.pauseBetweenBatches());
        }
        return total;
    }

    private void count(Rule rule, int rows) {
        MeterRegistry registry = meters.getIfAvailable();
        if (registry != null && rows > 0) registry.counter("hofaa.retention.rows.deleted", "rule", rule.name()).increment(rows);
    }

    private static void pause(Duration pause) {
        try {
            Thread.sleep(pause);
        } catch (InterruptedException e) {                // shutdown: stop between batches, as the rules ask
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Retention interrupted between batches", e);
        }
    }

    private static void check(Rule rule) {
        if (rule.name() == null || rule.name().isBlank()) throw new IllegalStateException("A retention rule needs a name");
        if (rule.table() == null || !TABLE.matcher(rule.table()).matches())
            throw new IllegalStateException("Retention rule " + rule.name() + ": table must look like schema.table");
        if (rule.where() == null || rule.where().isBlank() || rule.where().contains(";"))
            throw new IllegalStateException("Retention rule " + rule.name() + ": where must be one condition, without ';'");
    }
}
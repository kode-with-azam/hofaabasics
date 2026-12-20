package com.hofaabasics.platform.retention;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** hofaa.retention: what this service purges, in batches, within a nightly time budget (Step 6.13). */
@ConfigurationProperties("hofaa.retention")
public record RetentionProperties(
        boolean enabled,
        @DefaultValue("10m") Duration timeBudget,
        @DefaultValue("100ms") Duration pauseBetweenBatches,     // lets replicas and autovacuum keep up
        @DefaultValue("5000") int batchSize,
        @DefaultValue List<Rule> rules) {

    /** where: a condition from this repository's configuration, never from a request. */
    public record Rule(String name, String table, String where) {}
}
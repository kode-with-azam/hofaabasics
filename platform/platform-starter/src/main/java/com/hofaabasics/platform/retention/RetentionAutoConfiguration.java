package com.hofaabasics.platform.retention;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

/** On with hofaa.retention.enabled: true. Needs hofaa.shedlock.table too, which switches on scheduling and the lock. */
@AutoConfiguration
@ConditionalOnClass(name = "org.springframework.jdbc.core.simple.JdbcClient")
@ConditionalOnProperty(name = "hofaa.retention.enabled", havingValue = "true")
@EnableConfigurationProperties(RetentionProperties.class)
public class RetentionAutoConfiguration {

    @Bean
    RetentionJob retentionJob(JdbcClient jdbc, TransactionTemplate transaction, RetentionProperties props,
                              ObjectProvider<MeterRegistry> meters) {
        return new RetentionJob(jdbc, transaction, props, meters);
    }
}
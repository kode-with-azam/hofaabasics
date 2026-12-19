package com.hofaabasics.platform.scheduling;

import javax.sql.DataSource;
import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.core.Ordered;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.annotation.Order;
import io.micrometer.core.instrument.MeterRegistry;

/** Step 6.10, shared: scheduled jobs run on one instance at a time. On when a service names its lock table. */
@AutoConfiguration
@ConditionalOnClass(name = "net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider")
@ConditionalOnProperty(name = "hofaa.shedlock.table")
@EnableScheduling
@EnableSchedulerLock(defaultLockAtMostFor = "PT1M", order = Ordered.HIGHEST_PRECEDENCE + 100)   // ShedLock outermost: lock first
public class PlatformSchedulingAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    LockProvider lockProvider(DataSource dataSource, @Value("${hofaa.shedlock.table}") String table,
                              @Value("${spring.application.name}") String app, @Value("${server.port:0}") String port) {
        return new JdbcTemplateLockProvider(JdbcTemplateLockProvider.Configuration.builder()
                .withJdbcTemplate(new JdbcTemplate(dataSource))
                .withTableName(table)
                .usingDbTime()                                                      // one clock for all instances
                .withLockedByValue(app + ":" + port + ":" + ProcessHandle.current().pid())   // who holds it, readable
                .build());
    }

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE + 200)                // just inside the lock, outside any @Transactional
    JobMetricsAspect jobMetricsAspect(ObjectProvider<MeterRegistry> registry) {
        return new JobMetricsAspect(registry);
    }
}
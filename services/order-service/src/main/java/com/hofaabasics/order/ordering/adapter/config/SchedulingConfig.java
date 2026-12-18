package com.hofaabasics.order.ordering.adapter.config;

import javax.sql.DataSource;
import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@EnableSchedulerLock(defaultLockAtMostFor = "PT1M")
class SchedulingConfig {

    @Bean
    LockProvider lockProvider(DataSource dataSource,
                              @Value("${spring.application.name}") String app,
                              @Value("${server.port:8080}") int port) {
        return new JdbcTemplateLockProvider(JdbcTemplateLockProvider.Configuration.builder()
                .withJdbcTemplate(new JdbcTemplate(dataSource))
                .withTableName("orders.shedlock")
                .usingDbTime()                                                       // the database's clock decides
                .withLockedByValue(app + ":" + port + ":" + ProcessHandle.current().pid())   // tells two local instances apart
                .build());
    }
}
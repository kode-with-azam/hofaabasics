package com.hofaabasics.platform.outbox;

import com.hofaabasics.platform.aop.AuditTrail;
import com.hofaabasics.platform.aop.PlatformAopAutoConfiguration;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/** On when a service names its outbox table: hofaa.outbox.table: orders.outbox */
@AutoConfiguration(before = PlatformAopAutoConfiguration.class)   // so LoggingAuditTrail steps aside
@ConditionalOnClass(name = {"org.springframework.jdbc.core.simple.JdbcClient", "org.springframework.kafka.core.KafkaTemplate"})
@ConditionalOnProperty(name = "hofaa.outbox.table")
public class OutboxAutoConfiguration {

    private static final Pattern TABLE = Pattern.compile("[a-z][a-z0-9_]*\\.[a-z][a-z0-9_]*");   // schema.table, nothing else

    static String checked(String table) {
        if (!TABLE.matcher(table).matches()) {
            throw new IllegalStateException("hofaa.outbox.table must look like schema.table, got: " + table);
        }
        return table;
    }

    @Bean
    Outbox outbox(JdbcClient jdbc, JsonMapper json, @Value("${hofaa.outbox.table}") String table) {
        return new Outbox(jdbc, json, checked(table));
    }

    @Bean
    @ConditionalOnProperty(name = "hofaa.outbox.relay.enabled", havingValue = "true", matchIfMissing = true)
    OutboxRelay outboxRelay(JdbcClient jdbc, KafkaTemplate<String, String> kafka, TransactionTemplate transaction,
                            @Value("${hofaa.outbox.table}") String table,
                            @Value("${hofaa.outbox.relay.batch-size:100}") int batchSize) {
        return new OutboxRelay(jdbc, kafka, transaction, checked(table), batchSize);
    }

    @Bean
    AuditTrail outboxAuditTrail(Outbox outbox, @Value("${spring.application.name}") String sourceService,
                                @Value("${hofaa.tenant.default:hofaa}") String tenantId) {
        return new OutboxAuditTrail(outbox, sourceService, tenantId);
    }
}
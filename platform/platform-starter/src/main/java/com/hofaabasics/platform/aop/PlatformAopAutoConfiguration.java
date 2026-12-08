package com.hofaabasics.platform.aop;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureOrder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * The transaction gets order -100, the audit aspect -10. A larger number sits closer to the method,
 * so the transaction wraps the audit aspect: the audit entry commits or rolls back with the change.
 */
@AutoConfiguration
@AutoConfigureOrder(Ordered.HIGHEST_PRECEDENCE)   // before Spring Boot's own transaction setup, which then steps aside
@EnableTransactionManagement(order = Ordered.LOWEST_PRECEDENCE - 100)
public class PlatformAopAutoConfiguration {

    @Bean @ConditionalOnMissingBean
    AuditTrail auditTrail() { return new LoggingAuditTrail(); }

    @Bean @ConditionalOnMissingBean
    Entitlements entitlements() { return (tenantId, feature) -> true; }

    @Bean
    SpelArguments spelArguments() { return new SpelArguments(); }

    @Bean
    AuditAspect auditAspect(AuditTrail trail, SpelArguments spel) { return new AuditAspect(trail, spel); }

    @Bean
    RequiresFeatureAspect requiresFeatureAspect(Entitlements entitlements) { return new RequiresFeatureAspect(entitlements); }
}
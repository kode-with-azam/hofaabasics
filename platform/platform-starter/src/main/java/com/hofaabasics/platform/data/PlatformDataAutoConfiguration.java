package com.hofaabasics.platform.data;

import com.hofaabasics.platform.tenant.TenantContext;
import org.hibernate.cfg.AvailableSettings;
import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/** JPA auditing (the "auditor" bean lives in PlatformAuditorAutoConfiguration) and the Hibernate tenant resolver. */
@AutoConfiguration
@ConditionalOnClass(name = "org.springframework.data.jpa.domain.support.AuditingEntityListener")
@EnableJpaAuditing(auditorAwareRef = "auditor")
public class PlatformDataAutoConfiguration {

    /** Hibernate asks this for the current shop on every insert and query. */
    @Bean
    HibernatePropertiesCustomizer tenantResolver() {
        CurrentTenantIdentifierResolver<String> resolver = new CurrentTenantIdentifierResolver<>() {
            @Override public String resolveCurrentTenantIdentifier() { return TenantContext.current(); }
            @Override public boolean validateExistingCurrentSessions() { return true; }
        };
        return props -> props.put(AvailableSettings.MULTI_TENANT_IDENTIFIER_RESOLVER, resolver);
    }
}
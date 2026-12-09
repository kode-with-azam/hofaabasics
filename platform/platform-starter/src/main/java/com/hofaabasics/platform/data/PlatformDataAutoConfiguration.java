package com.hofaabasics.platform.data;

import com.hofaabasics.platform.tenant.TenantContext;
import java.util.Optional;
import org.hibernate.cfg.AvailableSettings;
import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

@AutoConfiguration
@ConditionalOnClass(name = "org.springframework.data.jpa.domain.support.AuditingEntityListener")
@EnableJpaAuditing(auditorAwareRef = "auditor")
public class PlatformDataAutoConfiguration {

    /** Who is changing the row: the token's subject from Phase 3, otherwise system:<service>. */
    @Bean
    AuditorAware<String> auditor(@Value("${spring.application.name}") String app) {
        return () -> Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
                .filter(Authentication::isAuthenticated)
                .filter(a -> !"anonymousUser".equals(a.getName()))
                .map(Authentication::getName)              // for a JWT this is the token's "sub"
                .or(() -> Optional.of("system:" + app));
    }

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
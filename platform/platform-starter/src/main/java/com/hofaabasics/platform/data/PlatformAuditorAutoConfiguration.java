package com.hofaabasics.platform.data;

import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;
import org.springframework.data.domain.AuditorAware;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** Who is changing data: the token's subject from Phase 3, otherwise system:<service>. Used by JPA and MongoDB auditing. */
@AutoConfiguration
@ConditionalOnClass(AuditorAware.class)
public class PlatformAuditorAutoConfiguration {

    @Bean
    AuditorAware<String> auditor(@Value("${spring.application.name}") String app) {
        return () -> Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
                .filter(Authentication::isAuthenticated)
                .filter(a -> !"anonymousUser".equals(a.getName()))
                .map(Authentication::getName)
                .or(() -> Optional.of("system:" + app));
    }
}
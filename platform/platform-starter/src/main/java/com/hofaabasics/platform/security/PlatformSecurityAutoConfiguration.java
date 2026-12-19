package com.hofaabasics.platform.security;

import com.hofaabasics.platform.aop.AuditTrail;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.transaction.PlatformTransactionManager;

/** One security chain for every service (Step 3.2): Keycloak JWTs, roles from realm_access, the same path rules everywhere. */
@AutoConfiguration
@EnableMethodSecurity                                              // allows @PreAuthorize on controller methods
@EnableConfigurationProperties(PlatformSecurityProperties.class)
public class PlatformSecurityAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(SecurityFilterChain.class)           // a service could replace it, but none should
    SecurityFilterChain api(HttpSecurity http, PlatformSecurityProperties props,
        ObjectProvider<AuditTrail> trail,
        ObjectProvider<PlatformTransactionManager> transactions) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())                      // stateless API with tokens, no cookies to forge
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> {
                    a.requestMatchers("/actuator/health/**", "/actuator/info", "/actuator/prometheus", "/v3/api-docs/**").permitAll();
                    props.publicGetPaths().forEach(p -> a.requestMatchers(HttpMethod.GET, p).permitAll());
                    props.publicPaths().forEach(p -> a.requestMatchers(p).permitAll());
                    a.requestMatchers("/actuator/**").hasRole("platform-root")                                  // Hofaabasics operators only
                     .requestMatchers("/internal/**").hasRole("internal-read")                                  // service to service (Step 10.5)
                     .requestMatchers("/api/platform/**").hasAnyRole("platform-root", "platform-support")       // Phase S1
                     .requestMatchers("/api/admin/**").hasAnyRole("tenant-admin", "tenant-support", "staff")    // finer permissions in Step S1.8
                     .anyRequest().authenticated();                                                             // everything else: any valid token
                })
                .exceptionHandling(e -> e.accessDeniedHandler(new AuditingAccessDeniedHandler(trail, transactions)))   // Step 6.11d
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(new KeycloakRoles())))
                .build();
    }
}
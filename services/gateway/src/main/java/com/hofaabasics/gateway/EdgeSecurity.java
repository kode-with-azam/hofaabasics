package com.hofaabasics.gateway;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

/** First token check at the edge. Each service checks again (zero trust, Step 3.2). */
@Configuration
class EdgeSecurity {

    @Bean
    SecurityWebFilterChain edge(ServerHttpSecurity http) {
        return http
            .csrf(ServerHttpSecurity.CsrfSpec::disable)                 // tokens, not cookies
            .authorizeExchange(a -> a
                .pathMatchers(HttpMethod.GET, "/api/products/**", "/api/prices/**").permitAll()  // anonymous browsing
                .pathMatchers("/api/webhooks/**").permitAll()           // the owning service checks the signature
                .pathMatchers("/actuator/health/**").permitAll()
                .anyExchange().authenticated())                         // roles are checked in each service
            .oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()))
            .build();
    }
}
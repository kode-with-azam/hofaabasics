package com.hofaabasics.gateway;

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.cloud.gateway.support.ipresolver.XForwardedRemoteAddressResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Mono;

/** Which bucket a request takes its rate-limit token from. */
@Configuration
class RateLimitKeys {

    @Bean
    KeyResolver userOrIpKeyResolver() {
        // Trust only the X-Forwarded-For entry our own proxy added (Envoy locally,
        // Envoy Gateway in Kubernetes), never what the client typed before it.
        var ipResolver = XForwardedRemoteAddressResolver.maxTrustedIndex(1);
        return exchange -> exchange.getPrincipal()
            .map(p -> "user:" + p.getName())                     // the token's subject (user id)
            .switchIfEmpty(Mono.fromSupplier(() ->
                "ip:" + ipResolver.resolve(exchange).getAddress().getHostAddress()));
    }
}
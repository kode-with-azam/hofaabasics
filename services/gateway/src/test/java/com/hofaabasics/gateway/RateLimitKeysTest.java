package com.hofaabasics.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.InetSocketAddress;
import java.security.Principal;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

class RateLimitKeysTest {

    private final KeyResolver resolver = new RateLimitKeys().userOrIpKeyResolver();
    private static final InetSocketAddress ENVOY = new InetSocketAddress("172.18.0.5", 41000);

    @Test
    void loggedInCallerIsLimitedByUserId() {
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/orders").remoteAddress(ENVOY))
            .mutate().principal(Mono.just((Principal) () -> "3f1c-alice-sub")).build();

        assertThat(resolver.resolve(exchange).block()).isEqualTo("user:3f1c-alice-sub");
    }

    @Test
    void anonymousCallerIsLimitedByTheAddressEnvoySaw() {
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/products")
            .remoteAddress(ENVOY)
            .header("X-Forwarded-For", "198.51.100.9"));            // added by Envoy

        assertThat(resolver.resolve(exchange).block()).isEqualTo("ip:198.51.100.9");
    }

    @Test
    void anAddressTheClientTypedIsIgnored() {
        // The client sent "X-Forwarded-For: 1.2.3.4" hoping for a fresh bucket;
        // Envoy appended the real address after it.
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/products")
            .remoteAddress(ENVOY)
            .header("X-Forwarded-For", "1.2.3.4, 198.51.100.9"));

        assertThat(resolver.resolve(exchange).block()).isEqualTo("ip:198.51.100.9");
    }
}
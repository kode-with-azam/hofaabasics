package com.hofaabasics.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;

class CorrelationIdFilterTest {

    private final CorrelationIdFilter filter = new CorrelationIdFilter();

    /** Runs the filter; returns {ID the service received, ID the caller got back}. */
    private String[] run(MockServerHttpRequest.BaseBuilder<?> request) {
        var exchange = MockServerWebExchange.from(request);
        var seen = new AtomicReference<ServerWebExchange>();
        filter.filter(exchange, e -> { seen.set(e); return e.getResponse().setComplete(); }).block();
        return new String[] {
            seen.get().getRequest().getHeaders().getFirst("X-Correlation-Id"),
            exchange.getResponse().getHeaders().getFirst("X-Correlation-Id")
        };
    }

    @Test
    void aRequestWithoutAnIdGetsANewOne() {
        String[] ids = run(MockServerHttpRequest.get("/api/orders"));

        assertThat(ids[0]).matches("[0-9a-f-]{36}");     // a UUID
        assertThat(ids[1]).isEqualTo(ids[0]);            // the caller sees the same ID the service got
    }

    @Test
    void aWellFormedIdFromTheCallerIsKept() {
        String[] ids = run(MockServerHttpRequest.get("/api/orders").header("X-Correlation-Id", "checkout-test-0001"));

        assertThat(ids).containsExactly("checkout-test-0001", "checkout-test-0001");
    }

    @Test
    void aMalformedIdIsReplaced() {
        String[] ids = run(MockServerHttpRequest.get("/api/orders").header("X-Correlation-Id", "fake id\nINFO admin logged in"));

        assertThat(ids[0]).matches("[0-9a-f-]{36}").isEqualTo(ids[1]);
    }
}
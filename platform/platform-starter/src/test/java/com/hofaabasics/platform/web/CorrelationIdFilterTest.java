package com.hofaabasics.platform.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.servlet.FilterChain;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class CorrelationIdFilterTest {

    private final CorrelationIdFilter filter = new CorrelationIdFilter();
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private final AtomicReference<String> idInsideRequest = new AtomicReference<>();
    private final FilterChain chain = (req, res) -> idInsideRequest.set(MDC.get("correlationId"));

    @Test
    void theGatewaysIdIsLoggedAndReturned() throws Exception {
        var request = new MockHttpServletRequest("GET", "/api/orders");
        request.addHeader("X-Correlation-Id", "checkout-test-0001");

        filter.doFilter(request, response, chain);

        assertThat(idInsideRequest.get()).isEqualTo("checkout-test-0001");     // every log line in the request has it
        assertThat(response.getHeader("X-Correlation-Id")).isEqualTo("checkout-test-0001");
        assertThat(MDC.get("correlationId")).isNull();                          // cleared afterwards
    }

    @Test
    void aDirectCallWithoutAnIdGetsANewOne() throws Exception {
        filter.doFilter(new MockHttpServletRequest("GET", "/api/orders"), response, chain);

        assertThat(idInsideRequest.get()).matches("[0-9a-f-]{36}").isEqualTo(response.getHeader("X-Correlation-Id"));
    }

    @Test
    void aMalformedIdIsReplaced() throws Exception {
        var request = new MockHttpServletRequest("GET", "/api/orders");
        request.addHeader("X-Correlation-Id", "fake id\nINFO admin logged in");

        filter.doFilter(request, response, chain);

        assertThat(idInsideRequest.get()).matches("[0-9a-f-]{36}");
    }

    @Test
    void theIdIsClearedEvenWhenTheRequestFails() {
        FilterChain failing = (req, res) -> { throw new IllegalStateException("boom"); };

        assertThatThrownBy(() -> filter.doFilter(new MockHttpServletRequest("GET", "/x"), response, failing))
                .isInstanceOf(IllegalStateException.class);
        assertThat(MDC.get("correlationId")).isNull();
    }
}
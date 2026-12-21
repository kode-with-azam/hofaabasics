package com.hofaabasics.payment.charging.adapter.out.provider;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpTimeoutException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

class ProviderFaultTest {

    private final ProviderFault fault = new ProviderFault();

    @Test
    void anUnhealthyProviderCounts() {
        assertThat(fault.test(HttpServerErrorException.create(HttpStatus.INTERNAL_SERVER_ERROR, "bug", HttpHeaders.EMPTY, null, null))).isTrue();
        assertThat(fault.test(new ResourceAccessException("slow", new HttpTimeoutException("Request cancelled")))).isTrue();   // counts, but is not retried
    }

    @Test
    void ourOwnBadRequestDoesNotCount() {
        assertThat(fault.test(HttpClientErrorException.create(HttpStatus.BAD_REQUEST, "bad", HttpHeaders.EMPTY, null, null))).isFalse();
    }
}
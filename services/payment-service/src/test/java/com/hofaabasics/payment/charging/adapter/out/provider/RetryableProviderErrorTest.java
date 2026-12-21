package com.hofaabasics.payment.charging.adapter.out.provider;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.ConnectException;
import java.net.http.HttpTimeoutException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

class RetryableProviderErrorTest {

    private final RetryableProviderError retryable = new RetryableProviderError();

    @Test
    void retriesABusyProvider() {
        assertThat(retryable.test(HttpServerErrorException.create(HttpStatus.SERVICE_UNAVAILABLE, "busy", HttpHeaders.EMPTY, null, null))).isTrue();
        assertThat(retryable.test(HttpClientErrorException.create(HttpStatus.TOO_MANY_REQUESTS, "slow down", HttpHeaders.EMPTY, null, null))).isTrue();
    }

    @Test
    void retriesWhenNothingWasSent() {
        assertThat(retryable.test(new ResourceAccessException("refused", new ConnectException("Connection refused")))).isTrue();
    }

    @Test
    void leavesReadTimeoutsToKafka() {                                     // the provider may already have charged; and 3 x 5 s is too long
        assertThat(retryable.test(new ResourceAccessException("slow", new HttpTimeoutException("Request cancelled")))).isFalse();
    }

    @Test
    void neverRetriesAnAnswerThatWillNotChange() {
        assertThat(retryable.test(HttpClientErrorException.create(HttpStatus.BAD_REQUEST, "bad", HttpHeaders.EMPTY, null, null))).isFalse();
        assertThat(retryable.test(HttpServerErrorException.create(HttpStatus.INTERNAL_SERVER_ERROR, "bug", HttpHeaders.EMPTY, null, null))).isFalse();
    }
}
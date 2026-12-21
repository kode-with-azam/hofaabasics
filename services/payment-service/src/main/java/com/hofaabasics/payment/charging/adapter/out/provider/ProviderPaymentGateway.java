package com.hofaabasics.payment.charging.adapter.out.provider;

import com.hofaabasics.payment.charging.domain.port.out.PaymentGateway;
import java.util.Map;
import java.util.UUID;
import java.time.Duration;
import java.net.http.HttpClient;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;

@Component
class ProviderPaymentGateway implements PaymentGateway {

    private final RestClient provider;

    ProviderPaymentGateway(@Value("${hofaa.clients.payment-provider.base-url}") String baseUrl,
        @Value("${hofaa.clients.payment-provider.connect-timeout}") Duration connectTimeout,
        @Value("${hofaa.clients.payment-provider.read-timeout}") Duration readTimeout) {
            var http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)          // Step 7.1: WireMock and HTTP/2 upgrade don't mix
                .connectTimeout(connectTimeout)                // Step 7.2
                .build();
            var factory = new JdkClientHttpRequestFactory(http);
            factory.setReadTimeout(readTimeout);                   // Step 7.2: the whole answer within 5 s, or HttpTimeoutException
            this.provider = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    @Override
    @Retry(name = "paymentProvider")                                   // Step 7.3
    @CircuitBreaker(name = "paymentProvider")                          // Step 7.4: fail fast while the provider is down
    @Bulkhead(name = "paymentProvider")                                // Step 7.5: guardrail for 7.7's retry job
    public ChargeResult charge(UUID orderId, String currency, long amountCents) {
        ProviderCharge charge = provider.post().uri("/v1/charges")
                .header("Idempotency-Key", orderId.toString())          // the provider charges an order at most once
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("amountCents", amountCents, "currency", currency))
                .retrieve()
                .body(ProviderCharge.class);
        boolean ok = charge != null && "succeeded".equals(charge.status());
        return new ChargeResult(ok ? "SUCCEEDED" : "DECLINED", charge == null ? null : charge.id());
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ProviderCharge(String id, String status) {}
}
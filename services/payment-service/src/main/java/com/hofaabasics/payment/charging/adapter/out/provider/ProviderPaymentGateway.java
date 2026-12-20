package com.hofaabasics.payment.charging.adapter.out.provider;

import com.hofaabasics.payment.charging.domain.port.out.PaymentGateway;
import java.util.Map;
import java.util.UUID;
import java.net.http.HttpClient;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.JdkClientHttpRequestFactory;

@Component
class ProviderPaymentGateway implements PaymentGateway {

    private final RestClient provider;

    ProviderPaymentGateway(@Value("${hofaa.clients.payment-provider.base-url}") String baseUrl) {
        var http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)          // plain HTTP/1.1: no HTTP/2 upgrade offer the server may mishandle
                .build();                                      // Step 7.1: still NO timeouts, on purpose (7.2)
        this.provider = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(new JdkClientHttpRequestFactory(http))
                .build();
    }

    @Override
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
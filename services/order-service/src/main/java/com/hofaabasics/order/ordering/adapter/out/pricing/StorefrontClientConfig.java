package com.hofaabasics.order.ordering.adapter.out.pricing;

import com.hofaabasics.platform.web.CorrelationIdPropagation;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
class StorefrontClientConfig {

    @Bean
    RestClient storefrontClient(RestClient.Builder builder,
                                @Value("${hofaa.clients.storefront.base-url}") String baseUrl,
                                @Value("${hofaa.clients.storefront.connect-timeout:500ms}") Duration connectTimeout,
                                @Value("${hofaa.clients.storefront.read-timeout:2s}") Duration readTimeout) {
        var http = HttpClient.newBuilder().connectTimeout(connectTimeout).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(readTimeout);                         // never wait forever for an answer
        return builder.baseUrl(baseUrl)
                .requestFactory(factory)
                .requestInterceptor(new CorrelationIdPropagation())  // storefront logs the same ID
                .build();
    }
}
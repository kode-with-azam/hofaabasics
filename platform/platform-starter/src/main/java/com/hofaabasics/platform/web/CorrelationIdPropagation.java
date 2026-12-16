package com.hofaabasics.platform.web;

import java.io.IOException;
import org.slf4j.MDC;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

/** Step 4.3, outgoing side: every RestClient call carries the current request's correlation ID. */
public class CorrelationIdPropagation implements ClientHttpRequestInterceptor {
    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution) throws IOException {
        String id = MDC.get(CorrelationIdFilter.MDC_KEY);
        if (id != null) request.getHeaders().set(CorrelationIdFilter.HEADER, id);
        return execution.execute(request, body);
    }
}
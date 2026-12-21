package com.hofaabasics.payment.charging.adapter.out.provider;

import java.net.ConnectException;
import java.net.http.HttpConnectTimeoutException;
import java.util.function.Predicate;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

/** Step 7.3: which provider failures the inner retry repeats. Public + no-arg: Resilience4j creates it from application.yml. */
public class RetryableProviderError implements Predicate<Throwable> {

    @Override
    public boolean test(Throwable ex) {
        if (ex instanceof HttpServerErrorException e) {                   // 502/503/504: busy or a gateway in front of it is
            int code = e.getStatusCode().value();
            return code == 502 || code == 503 || code == 504;            // a plain 500 is probably a bug: retrying won't help
        }
        if (ex instanceof HttpClientErrorException e) {
            return e.getStatusCode().value() == 429;                       // "too many requests": slow down, then try again
        }
        if (ex instanceof ResourceAccessException e) {                     // the I/O failures RestClient wraps
            Throwable cause = e.getCause();
            return cause instanceof ConnectException                       // refused: nothing was sent
                || cause instanceof HttpConnectTimeoutException;           // no connection in 1 s: nothing was sent
        }                                                                  // read timeout: maybe charged, too slow to repeat here
        return false;
    }
}
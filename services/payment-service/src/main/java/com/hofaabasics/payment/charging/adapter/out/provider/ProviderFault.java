package com.hofaabasics.payment.charging.adapter.out.provider;

import java.util.function.Predicate;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

/** Step 7.4: failures that say "the provider is unhealthy" and count towards opening the circuit. A 400 is our fault, not theirs. */
public class ProviderFault implements Predicate<Throwable> {

    @Override
    public boolean test(Throwable ex) {
        if (ex instanceof HttpServerErrorException) {
            return true;                                                   // any 5xx
        }
        if (ex instanceof HttpClientErrorException e) {
            return e.getStatusCode().value() == 429;                       // overloaded
        }
        return ex instanceof ResourceAccessException;                      // refused, connect or read timeout
    }
}
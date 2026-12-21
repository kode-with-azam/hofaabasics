package com.hofaabasics.payment.charging.domain.port.out;

/** Step 7.7a: the provider could not be asked, or did not answer in time. The charge may or may not have happened: try again later, same idempotency key. */
public class ProviderUnavailable extends RuntimeException {
    public ProviderUnavailable(Throwable cause) {
        super(cause.getClass().getSimpleName() + ": " + cause.getMessage(), cause);
    }
}
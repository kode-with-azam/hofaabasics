package com.hofaabasics.payment.charging.domain.port.out;

import java.util.UUID;

/** The card provider. Phase 7 wraps the adapter in timeouts, retry, a circuit breaker and a bulkhead. */
public interface PaymentGateway {

    ChargeResult charge(UUID orderId, String currency, long amountCents);

    record ChargeResult(String status, String providerRef) {}     // SUCCEEDED or DECLINED
}
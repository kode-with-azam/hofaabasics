package com.hofaabasics.payment.charging.domain.port.in;

import java.util.Optional;
import java.util.UUID;

public interface GetPaymentUseCase {

    /** Only the customer who placed the order sees its payment; anyone else gets nothing. */
    Optional<PaymentView> forCustomer(UUID orderId, String customerId);

    record PaymentView(UUID orderId, String status, String currency, long amountCents, String providerRef) {}
}
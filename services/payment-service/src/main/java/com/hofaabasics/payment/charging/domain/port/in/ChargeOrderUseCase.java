package com.hofaabasics.payment.charging.domain.port.in;

import java.util.UUID;

public interface ChargeOrderUseCase {

    void charge(OrderToCharge order);

    record OrderToCharge(UUID orderId, String customerId, String currency, long amountCents) {}
}
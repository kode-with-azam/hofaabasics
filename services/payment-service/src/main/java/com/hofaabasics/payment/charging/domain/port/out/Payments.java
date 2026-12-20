package com.hofaabasics.payment.charging.domain.port.out;

import com.hofaabasics.payment.charging.domain.port.in.ChargeOrderUseCase.OrderToCharge;
import com.hofaabasics.payment.charging.domain.port.in.GetPaymentUseCase.PaymentView;
import java.util.Optional;
import java.util.UUID;

public interface Payments {
    /** Records the payment as PENDING if it is new. True if it is (still) PENDING, so it should be charged now. */
    boolean startOrResume(OrderToCharge order);
    void finish(UUID orderId, String status, String providerRef);
    Optional<PaymentView> forCustomer(UUID orderId, String customerId);
}
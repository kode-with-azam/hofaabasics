package com.hofaabasics.payment.charging.domain.port.out;

import com.hofaabasics.payment.charging.domain.port.in.ChargeOrderUseCase.OrderToCharge;
import com.hofaabasics.payment.charging.domain.port.in.GetPaymentUseCase.PaymentView;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface Payments {
    /** Records the payment as PENDING if it is new. True if it is (still) PENDING, so it should be charged now. */
    boolean startOrResume(OrderToCharge order);

    /** The provider answered: SUCCEEDED or DECLINED. Applies only while the payment is PENDING or DEFERRED. */
    void finish(UUID orderId, String status, String providerRef);

    /** Step 7.7a: the provider could not be asked. Marks it DEFERRED, counts the attempt, schedules the next. Returns attempts so far. */
    int defer(UUID orderId, String reason);

    /** Step 7.7a: claims up to {@code limit} payments that are due again, each leased for 5 minutes so a crashed run cannot lose them. */
    List<DuePayment> claimDue(int limit);

    Optional<PaymentView> forCustomer(UUID orderId, String customerId);

    record DuePayment(OrderToCharge order, int attempts) {}
}
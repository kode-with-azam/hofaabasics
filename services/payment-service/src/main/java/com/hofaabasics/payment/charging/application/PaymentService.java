package com.hofaabasics.payment.charging.application;

import com.hofaabasics.payment.charging.domain.port.in.ChargeOrderUseCase;
import com.hofaabasics.payment.charging.domain.port.in.GetPaymentUseCase;
import com.hofaabasics.payment.charging.domain.port.in.RetryDeferredPaymentsUseCase;
import com.hofaabasics.payment.charging.domain.port.out.PaymentGateway;
import com.hofaabasics.payment.charging.domain.port.out.PaymentGateway.ChargeResult;
import com.hofaabasics.payment.charging.domain.port.out.Payments;
import com.hofaabasics.payment.charging.domain.port.out.Payments.DuePayment;
import com.hofaabasics.payment.charging.domain.port.out.ProviderUnavailable;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
class PaymentService implements ChargeOrderUseCase, GetPaymentUseCase, RetryDeferredPaymentsUseCase {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final Payments payments;
    private final PaymentGateway gateway;
    private final int maxAttempts;

    PaymentService(Payments payments, PaymentGateway gateway,
                   @Value("${hofaa.payments.deferred.max-attempts:10}") int maxAttempts) {
        this.payments = payments;
        this.gateway = gateway;
        this.maxAttempts = maxAttempts;
    }

    /** Deliberately not @Transactional: no database connection is held while the provider answers. */
    @Override
    public void charge(OrderToCharge order) {
        if (!payments.startOrResume(order)) {
            log.info("Payment for order {} is finished or DEFERRED (the retry job owns it); event ignored", order.orderId());
            return;
        }
        attempt(order);
    }

    /** Step 7.7a: the job's path. One payment's surprise must not stop the batch. */
    @Override
    public Integer retryDue(int limit) {
        List<DuePayment> due = payments.claimDue(limit);
        for (DuePayment payment : due) {
            try {
                attempt(payment.order());
            } catch (RuntimeException unexpected) {                       // e.g. a 400: a bug, not the provider's health
                payments.defer(payment.order().orderId(), unexpected.getClass().getSimpleName() + ": " + unexpected.getMessage());
                log.error("Retrying the payment for order {} failed unexpectedly", payment.order().orderId(), unexpected);
            }
        }
        return due.size();
    }

    /** One provider call. The provider answered -> finish. It could not be asked -> DEFERRED; never "paid" or "failed" without its answer. */
    private void attempt(OrderToCharge order) {
        try {
            ChargeResult result = gateway.charge(order.orderId(), order.currency(), order.amountCents());   // may be slow or fail
            payments.finish(order.orderId(), result.status(), result.providerRef());
            log.info("Payment for order {}: {}", order.orderId(), result.status());
        } catch (ProviderUnavailable unavailable) {
            int attempts = payments.defer(order.orderId(), unavailable.getMessage());
            if (attempts >= maxAttempts) {
                log.error("Payment for order {} still DEFERRED after {} attempts; needs a person: {}",
                        order.orderId(), attempts, unavailable.getMessage());
            } else {
                log.warn("Payment for order {} DEFERRED (attempt {}): {}", order.orderId(), attempts, unavailable.getMessage());
            }
        }
    }

    @Override
    public Optional<PaymentView> forCustomer(UUID orderId, String customerId) {
        return payments.forCustomer(orderId, customerId);
    }
}